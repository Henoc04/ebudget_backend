package com.expertise.ebudget.center.entity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegionRequest(
        Long id,

        @NotBlank(message = "Le nom de la région est obligatoire")
        @Size(max = 150, message = "Le nom ne peut pas dépasser 150 caractères")
        String name,

        @NotBlank(message = "Le code de la région est obligatoire")
        @Size(max = 20, message = "Le code ne peut pas dépasser 20 caractères")
        String code,

        Long managerId,

        StructureType type
) {}