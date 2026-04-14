package com.expertise.ebudget.center.mapper;

import com.expertise.ebudget.center.entity.*;
import jakarta.validation.Valid;
import org.springframework.stereotype.Service;

@Service
public class CenterMapper {

    public Center toCenter(@Valid CenterRequest request, Region region) {
        return Center.builder()
                .id(request.id())
                .name(request.name())
                .location(request.location())
                .manager(request.manager())
                .amount(request.amount())
                .iban(request.iban())
                .region(region)
                .type(request.type() != null ? request.type() : StructureType.CENTRE)
                .managerId(request.managerId())
                .build();
    }

    public CenterResponse fromCenter(Center center) {
        return new CenterResponse(
                center.getId(),
                center.getName(),
                center.getLocation(),
                center.getManager(),
                center.getAmount(),
                center.getIban(),
                center.getRegion() != null ? center.getRegion().getId() : null,
                center.getRegion() != null ? center.getRegion().getName() : null,
                center.getType(),
                center.getManagerId()
        );
    }
}