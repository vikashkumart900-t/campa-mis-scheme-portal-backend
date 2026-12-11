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
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "central_apo_sub_activities", schema = "mis_scheme")
@Getter
@Setter
public class CentralApoSubActivityEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "activity_id", nullable = false)
	private Long activityId;

	@Column(name = "sub_activity_name", nullable = false, length = 500)
	private String subActivityName;

	@Column(name = "unit", length = 100)
	private String unit;

	@Column(name = "display_order")
	private Integer displayOrder;

	@Column(name = "justification", columnDefinition = "TEXT")
	private String justification;

	@Column(name = "created_at", updatable = false)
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