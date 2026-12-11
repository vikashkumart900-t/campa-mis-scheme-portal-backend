package com.campa.mis.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "state_apo_components", schema = "mis_scheme")
@Data
@NoArgsConstructor
public class ApoComponentEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "scheme_id", nullable = false)
	private Long schemeId;

	@Column(name = "component_name", nullable = false, length = 500)
	private String componentName;

	private String unit;

	private String justification;

	private Integer displayOrder = 1;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@Column(name = "office_id")
	private Long officeId;
	
	@Column(name = "state_code")
	private String stateCode;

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