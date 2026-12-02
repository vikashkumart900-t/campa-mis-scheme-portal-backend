package com.campa.mis.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "gb_decisions", schema = "mis_scheme")
@Getter
@Setter
public class GbDecisionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "gb_decision_id")
	private Long gbDecisionId;

	@Column(name = "scheme_id", nullable = false, unique = true)
	private Long schemeId;

	@Column(name = "meeting_date", nullable = false)
	private LocalDate meetingDate;

	@Column(name = "agenda_item_no", nullable = false)
	private String agendaItemNo;

	@Column(name = "agenda_subject", nullable = false)
	private String agendaSubject;

	@Column(name = "gb_decision", nullable = false)
	private String gbDecision;

	@Column(name = "gb_remarks", nullable = false)
	private String gbRemarks;

	@Column(name = "meeting_minutes_file_name")
	private String meetingMinutesFileName;

	@Column(name = "meeting_minutes_file_data", columnDefinition = "bytea")
	private byte[] meetingMinutesFileData;

	@Column(name = "created_at")
	private OffsetDateTime createdAt;

	@Column(name = "updated_at")
	private OffsetDateTime updatedAt;

	@Column(name = "state_fund", precision = 19, scale = 2)
	private BigDecimal stateFund;

	@Column(name = "central_fund", precision = 19, scale = 2)
	private BigDecimal centralFund;

	@PrePersist
	protected void onCreate() {
		OffsetDateTime now = OffsetDateTime.now();
		createdAt = now;
		updatedAt = now;
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = OffsetDateTime.now();
	}
}