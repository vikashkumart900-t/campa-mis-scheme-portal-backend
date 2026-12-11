package com.campa.mis.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "state_apo_years", schema = "mis_scheme")
@Data
@NoArgsConstructor
public class ApoYearEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "scheme_id", nullable = false)
	private Long schemeId;

	@Column(name = "year_number", nullable = false)
	private Integer yearNumber;

	@Column(name = "year_label")
	private String yearLabel;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "office_id")
	private Long officeId;

	@Column(name = "state_code")
	private String stateCode;

	@PrePersist
	protected void onCreate() {
		createdAt = LocalDateTime.now();
	}
}