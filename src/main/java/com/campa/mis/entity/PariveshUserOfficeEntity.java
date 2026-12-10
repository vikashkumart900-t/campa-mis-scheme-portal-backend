package com.campa.mis.entity;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "parivesh_user_offices", schema = "mis_scheme")
@Data
public class PariveshUserOfficeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parivesh_user_id")
    private Long pariveshUserId;

    private String username;

    @Column(name = "full_name")
    private String fullName;

    @Column(name = "state_id")
    private Long stateId;

    @Column(name = "state_name")
    private String stateName;

    @Column(name = "role_id")
    private Long roleId;

    @Column(name = "role_name")
    private String roleName;

    @Column(name = "role_abbreviation")
    private String roleAbbreviation;

    @Column(name = "office_id")
    private Long officeId;

    @Column(name = "office_name")
    private String officeName;

    @Column(name = "office_type_id")
    private Long officeTypeId;

    @Column(name = "office_type_name")
    private String officeTypeName;

    @Column(name = "office_type_abbreviation")
    private String officeTypeAbbreviation;

    @Column(name = "sector_id")
    private Long sectorId;

    @Column(name = "sector_code")
    private String sectorCode;

    @Column(name = "sector_name")
    private String sectorName;

    @Column(name = "workgroup_id")
    private Long workgroupId;

    @Column(name = "workgroup_name")
    private String workgroupName;

    @Column(name = "user_type")
    private String userType;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}