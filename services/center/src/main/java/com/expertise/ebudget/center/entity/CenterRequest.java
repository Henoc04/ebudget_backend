package com.expertise.ebudget.center.entity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CenterRequest(
        Long id,
        @NotBlank(message = "The name of center is blank")
        String name,
        @NotBlank(message = "The location of center is blank")
        String location,
        String manager,
        @NotNull(message = "The amount of center must not be null")
        BigDecimal amount,
        String iban,
        Long regionId,
        StructureType type,
        Long managerId
) {}