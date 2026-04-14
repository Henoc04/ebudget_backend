package com.expertise.ebudget.budget.mapper;

import com.expertise.ebudget.budget.entity.nomenclature.CategoryResponse;
import com.expertise.ebudget.budget.entity.nomenclature.Nomenclature;
import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureRequest;
import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureResponse;
import com.expertise.ebudget.budget.entity.proof.NomenclatureProofResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@AllArgsConstructor
@Service
public class NomenclatureMapper {

    private final NomenclatureProofMapper nomenclatureProofMapper;

    public Nomenclature toNomenclature(@Valid NomenclatureRequest request) {
        return Nomenclature.builder()
                .code(request.code())
                .name(request.name())
                .description(request.description())
                .build();
    }

    public NomenclatureResponse fromNomenclature(Nomenclature nomenclature) {
        List<NomenclatureProofResponse> proofResponses = nomenclature.getNomenclatureProofs() != null
                ? nomenclature.getNomenclatureProofs().stream()
                        .map(nomenclatureProofMapper::fromNomenclatureProof)
                        .toList()
                : Collections.emptyList();

        return new NomenclatureResponse(
                nomenclature.getId(),
                nomenclature.getCode(),
                nomenclature.getName(),
                nomenclature.getDescription(),
                new CategoryResponse(
                        nomenclature.getCategory().getId(),
                        nomenclature.getCategory().getName()
                ),
                proofResponses
        );
    }
}
