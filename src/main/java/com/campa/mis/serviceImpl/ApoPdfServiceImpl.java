package com.campa.mis.serviceImpl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.color.PDColor;
import org.apache.pdfbox.pdmodel.graphics.color.PDDeviceRGB;
import org.springframework.stereotype.Service;

import com.campa.mis.dto.response.ApoActivityResponse;
import com.campa.mis.dto.response.ApoComponentResponse;
import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoSubActivityResponse;
import com.campa.mis.dto.response.ApoTargetResponse;
import com.campa.mis.dto.response.ApoYearResponse;
import com.campa.mis.entity.SchemeEntity;
import com.campa.mis.repo.SchemeRepository;
import com.campa.mis.service.ApoPdfService;
import com.campa.mis.service.ApoService;
import com.campa.mis.service.CentralApoService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ApoPdfServiceImpl implements ApoPdfService {

	private final ApoService apoService;
	public final SchemeRepository schemeRepository;
	private final CentralApoService centralApoService;

	// A4 Landscape
	private static final float PAGE_WIDTH = PDRectangle.A4.getHeight();
	private static final float PAGE_HEIGHT = PDRectangle.A4.getWidth();

	private static final float MARGIN = 30;
	private static final float TABLE_WIDTH = PAGE_WIDTH - (2 * MARGIN);

	private static final float ITEM_WIDTH = 190;
	private static final float UNIT_WIDTH = 50;

	private static final float BOTTOM_LIMIT = 55;

	private static final float FONT_SIZE = 7.5f;
	private static final float LINE_HEIGHT = 10f;

	// CAMPA theme
	private static final PDColor NAVY = new PDColor(new float[] { 0.09f, 0.19f, 0.33f }, PDDeviceRGB.INSTANCE);

	private static final PDColor BLUE = new PDColor(new float[] { 0.20f, 0.39f, 0.60f }, PDDeviceRGB.INSTANCE);

	private static final PDColor LIGHT_BLUE = new PDColor(new float[] { 0.87f, 0.92f, 0.97f }, PDDeviceRGB.INSTANCE);

	private static final PDColor LIGHT_GREY = new PDColor(new float[] { 0.95f, 0.96f, 0.97f }, PDDeviceRGB.INSTANCE);

	private static final PDColor WHITE = new PDColor(new float[] { 1f, 1f, 1f }, PDDeviceRGB.INSTANCE);

	private static final PDColor BLACK = new PDColor(new float[] { 0.12f, 0.12f, 0.12f }, PDDeviceRGB.INSTANCE);

	private static final PDColor BORDER = new PDColor(new float[] { 0.72f, 0.78f, 0.84f }, PDDeviceRGB.INSTANCE);

	@Override
	public byte[] generateApoPdf(Long schemeId, Long officeId) {

		ApoGetResponse response = apoService.getStateApo(schemeId, officeId);

		if (response == null) {
			throw new RuntimeException("APO details not found for scheme ID: " + schemeId);
		}

		try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {

			List<SchemeEntity> scheme = schemeRepository.findByIsActiveTrue();

			String schemeName = scheme.get(0).getSchemeName();

			PdfWriter writer = new PdfWriter(document, schemeName, response.years(), response.components());

			writer.createFirstPage();

			for (ApoComponentResponse component : response.components()) {
				writer.drawComponent(component);
			}

			writer.addPageNumbers();

			document.save(output);

			return output.toByteArray();

		} catch (IOException e) {
			throw new RuntimeException("Failed to generate APO PDF", e);
		}
	}

	private static class PdfWriter {

		private final PDDocument document;
		private final String schemeName;
		private final List<ApoYearResponse> years;
		private final List<ApoComponentResponse> components;

		private final float yearWidth;

		private PDPageContentStream content;
		private float y;

		PdfWriter(PDDocument document, String schemeName, List<ApoYearResponse> years,
				List<ApoComponentResponse> components) {

			this.document = document;
			this.schemeName = schemeName;
			this.years = years == null ? List.of() : years;
			this.components = components == null ? List.of() : components;

			int yearCount = Math.max(this.years.size(), 1);

			this.yearWidth = (TABLE_WIDTH - ITEM_WIDTH - UNIT_WIDTH) / yearCount;
		}

		void createFirstPage() throws IOException {

			createPage(false);

			drawMainHeading();

			drawSummary();
		}

		private void createPage(boolean repeatedHeader) throws IOException {

			if (content != null) {
				content.close();
			}

			PDPage page = new PDPage(new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth()));

			document.addPage(page);

			content = new PDPageContentStream(document, page);

			y = PAGE_HEIGHT - MARGIN;

			if (repeatedHeader) {
				drawRepeatedHeading();
				drawTableHeader();
			}
		}

		private void drawMainHeading() throws IOException {

			// Main heading background
			drawRectangle(MARGIN, y - 65, TABLE_WIDTH, 65, NAVY);

			drawText("ANNUAL PLAN OF OPERATION", MARGIN + 15, y - 40, 19, PDType1Font.HELVETICA_BOLD, WHITE);

			String schemeText = "Scheme: " + schemeName;

			drawText(schemeText, MARGIN + 15, y - 55, 9, PDType1Font.HELVETICA_BOLD, WHITE);

			y -= 80;

			String financialYears = buildFinancialYears();
			String legendText = " :  P = Physical Target  |  F = Financial Target";

			// Financial Years
			drawText(financialYears, MARGIN + 5, y, 9, PDType1Font.HELVETICA_BOLD, NAVY);

			// Calculate Financial Years text width
			float financialYearsWidth = getTextWidth(financialYears, PDType1Font.HELVETICA_BOLD, 9);

			// Legend beside Financial Years
			drawText(legendText, MARGIN + financialYearsWidth + 20, y, 9, PDType1Font.HELVETICA_BOLD, NAVY);

			y -= 25;
		}

		private String buildFinancialYears() {

			StringBuilder result = new StringBuilder("Financial Years: ");

			for (int i = 0; i < years.size(); i++) {

				result.append(years.get(i).yearLabel());

				if (i < years.size() - 1) {
					result.append(", ");
				}
			}

			return result.toString();
		}

		private void drawRepeatedHeading() throws IOException {

			drawText("CAMPA - ANNUAL PLAN OF OPERATION", MARGIN, y, 11, PDType1Font.HELVETICA_BOLD, NAVY);

			String schemeText = "SCHEME ID: " + schemeName;

			float textWidth = getTextWidth(schemeText, PDType1Font.HELVETICA_BOLD, 9);

			drawText(schemeText, PAGE_WIDTH - MARGIN - textWidth, y, 9, PDType1Font.HELVETICA_BOLD, BLACK);

			y -= 22;
		}

		private void drawSummary() throws IOException {

			int componentCount = components.size();

			int activityCount = components.stream().mapToInt(c -> c.activities() == null ? 0 : c.activities().size())
					.sum();

			int subActivityCount = components.stream().filter(c -> c.activities() != null)
					.flatMap(c -> c.activities().stream())
					.mapToInt(a -> a.subActivities() == null ? 0 : a.subActivities().size()).sum();

			float boxGap = 12;
			float boxWidth = (TABLE_WIDTH - (2 * boxGap)) / 3;
			float boxHeight = 42;

			drawSummaryBox(MARGIN, y, boxWidth, boxHeight, "TOTAL COMPONENTS", componentCount);

			drawSummaryBox(MARGIN + boxWidth + boxGap, y, boxWidth, boxHeight, "TOTAL ACTIVITIES", activityCount);

			drawSummaryBox(MARGIN + (boxWidth + boxGap) * 2, y, boxWidth, boxHeight, "TOTAL SUB-ACTIVITIES",
					subActivityCount);

			y -= boxHeight + 20;
		}

		private void drawSummaryBox(float x, float top, float width, float height, String label, int count)
				throws IOException {

			drawRectangle(x, top - height, width, height, LIGHT_BLUE);

			content.setStrokingColor(BORDER);
			content.setLineWidth(0.5f);

			content.addRect(x, top - height, width, height);

			content.stroke();

			drawText(String.valueOf(count), x + 10, top - 18, 15, PDType1Font.HELVETICA_BOLD, NAVY);

			drawText(label, x + 45, top - 23, 8, PDType1Font.HELVETICA_BOLD, BLUE);
		}

		private int componentCounter = 0;

		private void drawComponent(ApoComponentResponse component) throws IOException {

			componentCounter++;
			ensureSpace(100, false);

			y -= 5;

			String componentTitle = "Component " + componentCounter + ": " + component.componentName();

			// Component heading
			drawSectionBar(componentTitle, NAVY, WHITE, 12);

			y -= 15;

			// Target table header
			drawTableHeader();

			// Component-level targets
			if (component.targets() != null && !component.targets().isEmpty()) {

				drawTargetRow(component.componentName(), component.unit() == null ? "-" : component.unit(),
						component.targets());
			}

			// Activities
			if (component.activities() != null) {

				for (ApoActivityResponse activity : component.activities()) {
					drawActivity(activity);
				}
			}

			y -= 15;
		}

		private void drawActivity(ApoActivityResponse activity) throws IOException {

			ensureSpace(45, true);

			y -= 3;

			String activityTitle = "Activity: " + activity.activityName();

			drawSectionBar(activityTitle, LIGHT_BLUE, NAVY, 10);

			if (activity.subActivities() != null) {

				for (ApoSubActivityResponse subActivity : activity.subActivities()) {

					drawSubActivity(subActivity);
				}
			}
		}

		private void drawSubActivity(ApoSubActivityResponse subActivity) throws IOException {

			List<ApoTargetResponse> targets = subActivity.targets() == null ? List.of() : subActivity.targets();

			float rowHeight = calculateTargetRowHeight(subActivity.subActivityName(),
					subActivity.unit() == null ? "-" : subActivity.unit(), targets);

			ensureSpace(rowHeight + 5, true);

			// Sub-activity target row
			drawTargetRow(subActivity.subActivityName(), subActivity.unit() == null ? "-" : subActivity.unit(),
					targets);
		}

		private void drawTableHeader() throws IOException {

			float height = 30;
			float x = MARGIN;
			float top = y;

			drawCell(x, top, ITEM_WIDTH, height, "COMPONENT", NAVY, WHITE, true);

			x += ITEM_WIDTH;

			drawCell(x, top, UNIT_WIDTH, height, "UNIT", NAVY, WHITE, true);

			x += UNIT_WIDTH;

			for (ApoYearResponse year : years) {

				drawCell(x, top, yearWidth, height, year.yearLabel(), NAVY, WHITE, true);

				x += yearWidth;
			}

			y -= height;
		}

		private void drawTargetRow(String name, String unit, List<ApoTargetResponse> targets) throws IOException {

			float rowHeight = calculateTargetRowHeight(name, unit, targets);

			ensureSpace(rowHeight + 5, true);

			float x = MARGIN;
			float top = y;

			drawCell(x, top, ITEM_WIDTH, rowHeight, name, LIGHT_GREY, BLACK, true);

			x += ITEM_WIDTH;

			drawCell(x, top, UNIT_WIDTH, rowHeight, unit, LIGHT_GREY, BLACK, false);

			x += UNIT_WIDTH;

			for (ApoYearResponse year : years) {

				ApoTargetResponse target = findTarget(targets, year.yearNumber());

				String value;

				if (target == null) {

					value = "P: 0.00\nF: 0.00";

				} else {

					value = String.format(Locale.US, "P: %.2f\nF: %.2f",
							target.physicalTarget() == null ? 0.0 : target.physicalTarget(),
							target.financialTarget() == null ? 0.0 : target.financialTarget());
				}

				drawCell(x, top, yearWidth, rowHeight, value, WHITE, BLACK, false);

				x += yearWidth;
			}

			y -= rowHeight;
		}

		private float calculateTargetRowHeight(String name, String unit, List<ApoTargetResponse> targets)
				throws IOException {

			int maxLines = 2;

			List<String> nameLines = wrapText(cleanText(name), PDType1Font.HELVETICA_BOLD, FONT_SIZE, ITEM_WIDTH - 10);

			List<String> unitLines = wrapText(cleanText(unit), PDType1Font.HELVETICA, FONT_SIZE, UNIT_WIDTH - 8);

			maxLines = Math.max(maxLines, nameLines.size());
			maxLines = Math.max(maxLines, unitLines.size());

			return Math.max(38, (maxLines * LINE_HEIGHT) + 12);
		}

		private ApoTargetResponse findTarget(List<ApoTargetResponse> targets, Integer yearNumber) {

			if (targets == null) {
				return null;
			}

			return targets.stream().filter(t -> t.yearNumber() != null && t.yearNumber().equals(yearNumber)).findFirst()
					.orElse(null);
		}

		private void drawCell(float x, float top, float width, float height, String value, PDColor background,
				PDColor textColor, boolean bold) throws IOException {

			drawRectangle(x, top - height, width, height, background);

			// Cell border
			content.setStrokingColor(BORDER);
			content.setLineWidth(0.5f);

			content.addRect(x, top - height, width, height);

			content.stroke();

			PDType1Font font = bold ? PDType1Font.HELVETICA_BOLD : PDType1Font.HELVETICA;

			List<String> lines = new ArrayList<>();

			String[] paragraphs = value == null ? new String[] { "-" } : value.split("\n");

			for (String paragraph : paragraphs) {

				List<String> wrapped = wrapText(cleanText(paragraph), font, FONT_SIZE, width - 8);

				lines.addAll(wrapped);
			}

			if (lines.isEmpty()) {
				lines.add("-");
			}

			float totalTextHeight = lines.size() * LINE_HEIGHT;

			float textY = top - ((height - totalTextHeight) / 2) - FONT_SIZE;

			for (String line : lines) {

				float textWidth = getTextWidth(line, font, FONT_SIZE);

				float textX = x + (width - textWidth) / 2;

				if (textX < x + 4) {
					textX = x + 4;
				}

				drawText(line, textX, textY, FONT_SIZE, font, textColor);

				textY -= LINE_HEIGHT;
			}
		}

		private void drawSectionBar(String title, PDColor background, PDColor textColor, float fontSize)
				throws IOException {

			List<String> lines = wrapText(cleanText(title), PDType1Font.HELVETICA_BOLD, fontSize, TABLE_WIDTH - 20);

			float height = Math.max(23, (lines.size() * (fontSize + 3)) + 10);

			drawRectangle(MARGIN, y - height, TABLE_WIDTH, height, background);

			float textY = y - 15;

			for (String line : lines) {

				drawText(line, MARGIN + 10, textY, fontSize, PDType1Font.HELVETICA_BOLD, textColor);

				textY -= fontSize + 3;
			}

			y -= height + 8;
		}

		private void drawText(String text, float x, float y, float fontSize, PDType1Font font, PDColor color)
				throws IOException {

			content.beginText();

			content.setFont(font, fontSize);
			content.setNonStrokingColor(color);

			content.newLineAtOffset(x, y);

			content.showText(cleanText(text));

			content.endText();
		}

		private void drawRectangle(float x, float y, float width, float height, PDColor color) throws IOException {

			content.setNonStrokingColor(color);

			content.addRect(x, y, width, height);

			content.fill();
		}

		private List<String> wrapText(String text, PDType1Font font, float fontSize, float maxWidth)
				throws IOException {

			List<String> lines = new ArrayList<>();

			if (text == null || text.isBlank()) {
				lines.add("-");
				return lines;
			}

			StringBuilder currentLine = new StringBuilder();

			for (String word : text.split("\\s+")) {

				String test = currentLine.length() == 0 ? word : currentLine + " " + word;

				if (getTextWidth(test, font, fontSize) > maxWidth && currentLine.length() > 0) {

					lines.add(currentLine.toString());

					currentLine = new StringBuilder(word);

				} else {

					if (currentLine.length() > 0) {
						currentLine.append(" ");
					}

					currentLine.append(word);
				}
			}

			if (currentLine.length() > 0) {
				lines.add(currentLine.toString());
			}

			return lines;
		}

		private float calculateWrappedHeight(String text, float maxWidth, float fontSize, PDType1Font font)
				throws IOException {

			return wrapText(cleanText(text), font, fontSize, maxWidth).size() * (fontSize + 3);
		}

		private float getTextWidth(String text, PDType1Font font, float fontSize) throws IOException {

			return font.getStringWidth(cleanText(text)) / 1000 * fontSize;
		}

		private String cleanText(String text) {

			if (text == null || text.isBlank()) {
				return "-";
			}

			// Standard Helvetica supports WinAnsi characters.
			// Replace unsupported characters safely.
			return text.replaceAll("[^\\x20-\\x7E]", "?");
		}

		private void ensureSpace(float requiredHeight, boolean repeatTableHeader) throws IOException {

			if (y - requiredHeight < BOTTOM_LIMIT) {

				createPage(false);

				if (repeatTableHeader) {
					drawRepeatedHeading();
					drawTableHeader();
				}
			}
		}

		void addPageNumbers() throws IOException {

			if (content != null) {
				content.close();
				content = null;
			}

			int totalPages = document.getNumberOfPages();

			for (int i = 0; i < totalPages; i++) {

				PDPage page = document.getPage(i);

				try (PDPageContentStream footer = new PDPageContentStream(document, page,
						PDPageContentStream.AppendMode.APPEND, true, true)) {

					// Footer separator
					footer.setStrokingColor(BLUE);
					footer.setLineWidth(0.5f);

					footer.moveTo(MARGIN, 35);
					footer.lineTo(PAGE_WIDTH - MARGIN, 35);
					footer.stroke();

					// Left footer
					footer.beginText();

					footer.setFont(PDType1Font.HELVETICA, 8);

					footer.setNonStrokingColor(NAVY);

					footer.newLineAtOffset(MARGIN, 22);

					footer.showText("CAMPA - Annual Plan of Operation | " + schemeName);

					footer.endText();

					// Right footer
					String pageText = "Page " + (i + 1) + " of " + totalPages;

					float pageTextWidth = PDType1Font.HELVETICA.getStringWidth(pageText) / 1000 * 8;

					footer.beginText();

					footer.setFont(PDType1Font.HELVETICA, 8);

					footer.setNonStrokingColor(NAVY);

					footer.newLineAtOffset(PAGE_WIDTH - MARGIN - pageTextWidth, 22);

					footer.showText(pageText);

					footer.endText();
				}
			}
		}
	}

	@Override
	public byte[] generateCentralApoPdf(Long schemeId,Long organizationId) {

		ApoGetResponse response = centralApoService.getCentralApo(schemeId,organizationId);

		if (response == null) {
			throw new RuntimeException("Central APO details not found for scheme ID: " + schemeId);
		}

		return generatePdf(schemeId, response);
	}


	// COMMON PDF GENERATOR
	private byte[] generatePdf(Long schemeId, ApoGetResponse response) {

		try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {

			// Fetch actual scheme name
			SchemeEntity scheme = schemeRepository.findById(schemeId)
					.orElseThrow(() -> new RuntimeException("Scheme not found with ID: " + schemeId));

			String schemeName = scheme.getSchemeName();

			// Reuse same PDF writer for State and Central APO
			PdfWriter writer = new PdfWriter(document, schemeName, response.years(), response.components());

			writer.createFirstPage();

			for (ApoComponentResponse component : response.components()) {
				writer.drawComponent(component);
			}

			writer.addPageNumbers();

			document.save(output);

			return output.toByteArray();

		} catch (IOException e) {

			throw new RuntimeException("Failed to generate APO PDF for scheme ID: " + schemeId, e);
		}
	}
}
