package com.campa.mis.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "central_apo_year_targets", schema = "mis_scheme")
@Getter
@Setter
public class CentralApoYearTargetEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "component_id")
	private Long componentId;

	@Column(name = "activity_id")
	private Long activityId;

	@Column(name = "sub_activity_id")
	private Long subActivityId;

	@Column(name = "year_id")
	private Long yearId;

	@Column(name = "physical_target")
	private BigDecimal physicalTarget;

	@Column(name = "financial_target")
	private BigDecimal financialTarget;

	@Column(name = "target_value")
	private BigDecimal targetValue;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;
}