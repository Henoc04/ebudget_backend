package com.expertise.ebudget.center.mapper;

import com.expertise.ebudget.center.entity.Region;
import com.expertise.ebudget.center.entity.RegionRequest;
import com.expertise.ebudget.center.entity.RegionResponse;
import jakarta.validation.Valid;
import org.springframework.stereotype.Service;

@Service
public class RegionMapper {

    public Region toRegion(@Valid RegionRequest request) {
        return Region.builder()
                .id(request.id())
                .name(request.name())
                .code(request.code().toUpperCase())
                .managerId(request.managerId())
                .type(request.type())
                .build();
    }

    public RegionResponse fromRegion(Region region) {
        return new RegionResponse(
                region.getId(),
                region.getName(),
                region.getCode(),
                region.getManagerId(),
                null, // managerName resolved client-side
                region.getType(),
                region.getCreatedAt()
        );
    }
}