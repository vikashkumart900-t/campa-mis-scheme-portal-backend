package com.campa.mis.dto.response;

public record PariveshRoleOfficeDto(

        String roleName,

        Long roleId,

        Long officeId,

        String officeName,

        String officeTypeAbbreviation,

        Long officeTypeId,

        String officeTypeName,

        String roleAbbreviation,

        Long sectorId,

        String sectorCode,

        String sectorName,

        String workgroupName,

        Long workgroupId

) {}