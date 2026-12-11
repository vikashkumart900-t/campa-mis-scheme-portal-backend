package com.campa.mis.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;

@Entity
@Table(name = "central_apo_decision", schema = "mis_scheme", uniqueConstraints = {
		@UniqueConstraint(columnNames = { "scheme_id", "organization_id" }) })
@Data
public class CentralApoDecisionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "scheme_id", nullable = false)
	private Long schemeId;

	@Column(name = "organization_id", nullable = false)
	private Long organizationId;

	@Column(name = "ia_decision")
	private String iaDecision;

	@Column(name = "hod_decision")
	private String hodDecision;

	@Column(name = "hod_remarks")
	private String hodRemarks;

	@Column(name = "pd_decision")
	private String pdDecision;

	@Column(name = "pd_remarks")
	private String pdRemarks;

	@Column(name = "campa_decision")
	private String campaDecision;

	@Column(name = "campa_remarks")
	private String campaRemarks;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;
}