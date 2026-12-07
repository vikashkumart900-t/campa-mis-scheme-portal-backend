package com.campa.mis.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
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

	@Column(name = "decision", nullable = false, length = 50)
	private String decision;

	@Column(name = "remarks", nullable = false, columnDefinition = "TEXT")
	private String remarks;

	@Column(name = "created_at", updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@Column(name = "state_code", length = 10)
	private String stateCode;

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