
package com.campa.mis.serviceImpl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.color.PDColor;
import org.apache.pdfbox.pdmodel.graphics.color.PDDeviceRGB;
import org.springframework.stereotype.Service;

import com.campa.mis.dto.response.ApoGetResponse;
import com.campa.mis.dto.response.ApoComponentResponse;
import com.campa.mis.dto.response.ApoActivityResponse;
import com.campa.mis.dto.response.ApoSubActivityResponse;
import com.campa.mis.dto.response.ApoTargetResponse;
import com.campa.mis.dto.response.ApoYearResponse;
import com.campa.mis.service.ApoPdfService;
import com.campa.mis.service.ApoService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ApoPdfServiceImpl implements ApoPdfService {

	private final ApoService apoService;

	private static final float PAGE_WIDTH = PDRectangle.A4.getHeight();
	private static final float PAGE_HEIGHT = PDRectangle.A4.getWidth();

	private static final float MARGIN = 30;
	private static final float TABLE_WIDTH = PAGE_WIDTH - (2 * MARGIN);

	private static final float ITEM_WIDTH = 155;
	private static final float UNIT_WIDTH = 42;
	private static final float YEAR_WIDTH = (TABLE_WIDTH - ITEM_WIDTH - UNIT_WIDTH) / 5;

	private static final float BOTTOM_LIMIT = 55;

	private static final PDColor NAVY = new PDColor(new float[] { 0.09f, 0.19f, 0.33f }, PDDeviceRGB.INSTANCE);

	private static final PDColor BLUE = new PDColor(new float[] { 0.20f, 0.39f, 0.60f }, PDDeviceRGB.INSTANCE);

	private static final PDColor LIGHT_BLUE = new PDColor(new float[] { 0.87f, 0.92f, 0.97f }, PDDeviceRGB.INSTANCE);

	private static final PDColor LIGHT_GREY = new PDColor(new float[] { 0.95f, 0.96f, 0.97f }, PDDeviceRGB.INSTANCE);

	private static final PDColor WHITE = new PDColor(new float[] { 1f, 1f, 1f }, PDDeviceRGB.INSTANCE);

	private static final PDColor BLACK = new PDColor(new float[] { 0.12f, 0.12f, 0.12f }, PDDeviceRGB.INSTANCE);

	@Override
	public byte[] generateApoPdf(Long schemeId) {

		ApoGetResponse response = apoService.getStateApo(schemeId);

		if (response == null) {
			throw new RuntimeException("APO details not found for scheme ID: " + schemeId);
		}

		try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {

			PdfWriter writer = new PdfWriter(document, schemeId, response.years());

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
		private final Long schemeId;
		private final List<ApoYearResponse> years;

		private PDPageContentStream content;
		private float y;

		PdfWriter(PDDocument document, Long schemeId, List<ApoYearResponse> years) {

			this.document = document;
			this.schemeId = schemeId;
			this.years = years;
		}

		// --------------------------------------------------
		// PAGE CREATION
		// --------------------------------------------------

		void createFirstPage() throws IOException {

			createPage(false);

			drawMainHeading();

//			drawTableHeader();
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

			drawText("ANNUAL PLAN OF OPERATION", MARGIN, y, 19, PDType1Font.HELVETICA_BOLD, NAVY);

			y -= 25;

			drawText("CAMPA", MARGIN, y, 13, PDType1Font.HELVETICA_BOLD, BLUE);

			drawText("SCHEME ID: " + schemeId, PAGE_WIDTH - 160, y, 10, PDType1Font.HELVETICA_BOLD, BLACK);

			y -= 20;

			String financialYears = "Financial Years: ";

			for (int i = 0; i < years.size(); i++) {
				financialYears += years.get(i).yearLabel();

				if (i < years.size() - 1) {
					financialYears += ", ";
				}
			}

			drawText(financialYears, MARGIN, y, 9, PDType1Font.HELVETICA, BLACK);

			y -= 20;
		}

		private void drawRepeatedHeading() throws IOException {

			drawText("CAMPA - ANNUAL PLAN OF OPERATION", MARGIN, y, 11, PDType1Font.HELVETICA_BOLD, NAVY);

			drawText("SCHEME ID: " + schemeId, PAGE_WIDTH - 150, y, 9, PDType1Font.HELVETICA_BOLD, BLACK);

			y -= 25;
		}

		// --------------------------------------------------
		// COMPONENT SECTION
		// --------------------------------------------------

		void drawComponent(ApoComponentResponse component) throws IOException {

			ensureSpace(100, false);

			y -= 5;

			// Component heading
			drawRectangle(MARGIN, y - 22, TABLE_WIDTH, 25, NAVY);

			drawText(component.componentName(), MARGIN + 10, y - 14, 12, PDType1Font.HELVETICA_BOLD, WHITE);

			y -= 35;

			// Component unit
			drawText("Unit: " + (component.unit() == null ? "-" : component.unit()), MARGIN + 5, y, 9,
					PDType1Font.HELVETICA_BOLD, BLACK);

			y -= 15;

			// Component justification
			String justification = component.justification() == null ? "-" : component.justification();

			drawWrappedText("Justification: " + justification, MARGIN + 5, y, TABLE_WIDTH - 10, 8,
					PDType1Font.HELVETICA, BLACK);

			y -= 20;

			// Only one table header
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

			y -= 20;
		}
		// --------------------------------------------------
		// ACTIVITY SECTION
		// --------------------------------------------------

		private void drawActivity(ApoActivityResponse activity) throws IOException {

			ensureSpace(65, true);

			y -= 5;

			drawRectangle(MARGIN, y - 20, TABLE_WIDTH, 22, LIGHT_BLUE);

			drawText(activity.activityName(), MARGIN + 10, y - 13, 10, PDType1Font.HELVETICA_BOLD, NAVY);

			y -= 30;

			if (activity.subActivities() != null) {

				for (ApoSubActivityResponse subActivity : activity.subActivities()) {

					drawSubActivity(subActivity);
				}
			}
		}

		// --------------------------------------------------
		// SUB-ACTIVITY SECTION
		// --------------------------------------------------

		private void drawSubActivity(ApoSubActivityResponse subActivity) throws IOException {

			String justification = subActivity.justification() == null || subActivity.justification().isBlank() ? "-"
					: subActivity.justification();

			float justificationHeight = calculateWrappedHeight("Justification: " + justification, TABLE_WIDTH - 15, 8,
					PDType1Font.HELVETICA);

			ensureSpace(43 + justificationHeight, true);

			List<ApoTargetResponse> targets = subActivity.targets() == null ? List.of() : subActivity.targets();

			drawTargetRow(subActivity.subActivityName(), subActivity.unit() == null ? "-" : subActivity.unit(),
					targets);

			// Justification row
			float textY = y - 2;

			drawWrappedText("Justification: " + justification, MARGIN + 8, textY, TABLE_WIDTH - 16, 8,
					PDType1Font.HELVETICA, BLACK);

			y -= justificationHeight + 12;
		}

		// --------------------------------------------------
		// TABLE HEADER
		// --------------------------------------------------

		private void drawTableHeader() throws IOException {

			float height = 28;

			float x = MARGIN;
			float top = y;

			drawCell(x, top, ITEM_WIDTH, height, "COMPONENT / SUB-ACTIVITY", NAVY, WHITE, true);

			x += ITEM_WIDTH;

			drawCell(x, top, UNIT_WIDTH, height, "UNIT", NAVY, WHITE, true);

			x += UNIT_WIDTH;

			for (ApoYearResponse year : years) {

				drawCell(x, top, YEAR_WIDTH, height, year.yearLabel(), NAVY, WHITE, true);

				x += YEAR_WIDTH;
			}

			y -= height;
		}

		// --------------------------------------------------
		// TARGET ROW
		// --------------------------------------------------

		private void drawTargetRow(String name, String unit, List<ApoTargetResponse> targets) throws IOException {

			float rowHeight = 38;

			ensureSpace(rowHeight + 5, true);

			float x = MARGIN;
			float top = y;

			drawCell(x, top, ITEM_WIDTH, rowHeight, name, LIGHT_GREY, BLACK, true);

			x += ITEM_WIDTH;

			drawCell(x, top, UNIT_WIDTH, rowHeight, unit, LIGHT_GREY, BLACK, true);

			x += UNIT_WIDTH;

			for (ApoYearResponse year : years) {

				ApoTargetResponse target = findTarget(targets, year.yearNumber());

				String value;

				if (target == null) {
					value = "P: 0.00\nF: 0.00";
				} else {
					value = String.format(java.util.Locale.US, "P: %.2f\nF: %.2f",
							target.physicalTarget() == null ? 0.0 : target.physicalTarget(),
							target.financialTarget() == null ? 0.0 : target.financialTarget());
				}

				drawCell(x, top, YEAR_WIDTH, rowHeight, value, WHITE, BLACK, false);

				x += YEAR_WIDTH;
			}

			y -= rowHeight;
		}

		private ApoTargetResponse findTarget(List<ApoTargetResponse> targets, Integer yearNumber) {

			if (targets == null) {
				return null;
			}

			return targets.stream().filter(t -> t.yearNumber() != null && t.yearNumber().equals(yearNumber)).findFirst()
					.orElse(null);
		}

		// --------------------------------------------------
		// TABLE CELL
		// --------------------------------------------------

		private void drawCell(float x, float top, float width, float height, String value, PDColor background,
				PDColor textColor, boolean bold) throws IOException {

			drawRectangle(x, top - height, width, height, background);

			// Cell border
			content.setStrokingColor(BLUE);
			content.setLineWidth(0.4f);

			content.addRect(x, top - height, width, height);

			content.stroke();

			PDType1Font font = bold ? PDType1Font.HELVETICA_BOLD : PDType1Font.HELVETICA;

			String[] lines = value == null ? new String[] { "-" } : value.split("\n");

			float fontSize = 7.5f;

			float textY = top - 13;

			for (String line : lines) {

				float textWidth = getTextWidth(line, font, fontSize);

				float textX = x + (width - textWidth) / 2;

				if (textX < x + 3) {
					textX = x + 3;
				}

				drawText(line, textX, textY, fontSize, font, textColor);

				textY -= 12;
			}
		}

		// --------------------------------------------------
		// DRAWING HELPERS
		// --------------------------------------------------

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

		private void drawWrappedText(String text, float x, float startY, float maxWidth, float fontSize,
				PDType1Font font, PDColor color) throws IOException {

			List<String> lines = wrapText(cleanText(text), font, fontSize, maxWidth);

			float currentY = startY;

			for (String line : lines) {

				drawText(line, x, currentY, fontSize, font, color);

				currentY -= fontSize + 3;
			}
		}

		private List<String> wrapText(String text, PDType1Font font, float fontSize, float maxWidth)
				throws IOException {

			List<String> lines = new ArrayList<>();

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

			if (text == null) {
				return "-";
			}

			// Standard Helvetica supports WinAnsi characters.
			// Replace unsupported characters safely.
			return text.replaceAll("[^\\x20-\\x7E]", "?");
		}

		// --------------------------------------------------
		// PAGE SPACE MANAGEMENT
		// --------------------------------------------------

		private void ensureSpace(float requiredHeight, boolean repeatTableHeader) throws IOException {

			if (y - requiredHeight < BOTTOM_LIMIT) {

				createPage(false);

				if (repeatTableHeader) {
					drawRepeatedHeading();
					drawTableHeader();
				}
			}
		}

		// --------------------------------------------------
		// PAGE NUMBERS
		// --------------------------------------------------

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

					footer.setStrokingColor(BLUE);
					footer.setLineWidth(0.5f);

					footer.moveTo(MARGIN, 35);
					footer.lineTo(PAGE_WIDTH - MARGIN, 35);
					footer.stroke();

					footer.beginText();

					footer.setFont(PDType1Font.HELVETICA, 8);

					footer.setNonStrokingColor(NAVY);

					footer.newLineAtOffset(MARGIN, 22);

					footer.showText("CAMPA - Annual Plan of Operation | Scheme ID: " + schemeId);

					String pageText = "Page " + (i + 1) + " of " + totalPages;

					float textWidth = PDType1Font.HELVETICA.getStringWidth(pageText) / 1000 * 8;

					footer.newLineAtOffset(PAGE_WIDTH - (2 * MARGIN) - textWidth, 0);

					footer.showText(pageText);

					footer.endText();
				}
			}
		}
	}
}
