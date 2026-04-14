package com.expertise.ebudget.center.entity;

import java.time.LocalDateTime;

public record RegionResponse(
        Long id,
        String name,
        String code,
        Long managerId,
        String managerName,
        StructureType type,
        LocalDateTime createdAt
) {}