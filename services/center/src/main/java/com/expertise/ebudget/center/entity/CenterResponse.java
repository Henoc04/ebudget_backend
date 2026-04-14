package com.expertise.ebudget.center.entity;

import java.math.BigDecimal;

public record CenterResponse(
        Long id,
        String name,
        String location,
        String manager,
        BigDecimal amount,
        String iban,
        Long regionId,
        String regionName,
        StructureType type,
        Long managerId
) {}