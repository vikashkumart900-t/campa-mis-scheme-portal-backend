package com.campa.mis.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "state_apo_year_targets", schema = "mis_scheme")
@Data
@NoArgsConstructor
public class ApoYearTargetEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "year_id", nullable = false)
	private Long yearId;

	@Column(name = "component_id")
	private Long componentId;

	@Column(name = "sub_activity_id")
	private Long subActivityId;

	@Column(name = "physical_target", precision = 15, scale = 2)
	private BigDecimal physicalTarget = BigDecimal.ZERO;

	@Column(name = "financial_target", precision = 15, scale = 2)
	private BigDecimal financialTarget = BigDecimal.ZERO;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@PrePersist
	protected void onCreate() {
		createdAt = LocalDateTime.now();
		updatedAt = LocalDateTime.now();
	}

	@PreUpdate
	protected void onUpdate() {
		updatedAt = LocalDateTime.now();
	}
}