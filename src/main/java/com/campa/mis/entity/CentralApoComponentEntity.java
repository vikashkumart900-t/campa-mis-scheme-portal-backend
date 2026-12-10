package com.campa.mis.entity;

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
@Table(name = "central_apo_components", schema = "mis_scheme")
@Getter
@Setter
public class CentralApoComponentEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "scheme_id", nullable = false)
	private Long schemeId;

	@Column(name = "component_name", nullable = false, length = 500)
	private String componentName;

	@Column(name = "unit", length = 100)
	private String unit;

	@Column(name = "justification", columnDefinition = "TEXT")
	private String justification;

	@Column(name = "display_order")
	private Integer displayOrder;

	@Column(name = "organization_id")
	private Long organizationId;

	@Column(name = "created_at", updatable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;
}