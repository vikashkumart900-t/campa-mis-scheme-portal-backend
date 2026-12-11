package com.campa.mis.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "state_apo_sub_activities", schema = "mis_scheme")
@Data
@NoArgsConstructor
public class ApoSubActivityEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "activity_id", nullable = false)
	private Long activityId;

	@Column(name = "sub_activity_name", nullable = false, length = 500)
	private String subActivityName;

	private String unit;

	private String justification;

	private Integer displayOrder = 1;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	@Column(name = "updated_at")
	private LocalDateTime updatedAt;

	@Column(name = "kml_file", columnDefinition = "BYTEA")
	private byte[] kmlFile;

	@Column(name = "image_file", columnDefinition = "BYTEA")
	private byte[] imageFile;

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