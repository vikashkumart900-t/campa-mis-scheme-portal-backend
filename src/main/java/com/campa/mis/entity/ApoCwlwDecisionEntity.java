package com.campa.mis.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "apo_cwlw_decisions", schema = "mis_scheme", uniqueConstraints = {
		@UniqueConstraint(name = "uq_cwlw_scheme_office", columnNames = { "scheme_id", "office_id" }) })
@Data
@NoArgsConstructor
public class ApoCwlwDecisionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "scheme_id", nullable = false)
	private Long schemeId;

	@Column(name = "office_id", nullable = false)
	private Long officeId;

	@Column(name = "cwlw_decision")
	private String cwlwDecision;

	@Column(name = "cwlw_remarks")
	private String cwlwRemarks;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@Column(name = "state_code", length = 10)
	private String stateCode;

	@Column(name = "pd_decision")
	private String pdDecision;

	@Column(name = "pd_remarks")
	private String pdRemarks;

	@Column(name = "campa_decision")
	private String campaDecision;

	@Column(name = "campa_remarks")
	private String campaRemarks;

	@PrePersist
	protected void onCreate() {
		LocalDateTime now = LocalDateTime.now();
		createdAt = now;
		updatedAt = now;
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();

	}
}