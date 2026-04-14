package com.expertise.ebudget.budget.mapper;

import com.expertise.ebudget.budget.entity.nomenclature.Nomenclature;
import com.expertise.ebudget.budget.entity.proof.NomenclatureProof;
import com.expertise.ebudget.budget.entity.proof.NomenclatureProofRequest;
import com.expertise.ebudget.budget.entity.proof.NomenclatureProofResponse;
import com.expertise.ebudget.budget.entity.proof.NomenclatureSimpleResponse;
import jakarta.validation.Valid;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class NomenclatureProofMapper {

    public NomenclatureProof toNomenclatureProof(@Valid NomenclatureProofRequest request) {
        return NomenclatureProof.builder()
                .name(request.name())
                .build();
    }

    public NomenclatureProofResponse fromNomenclatureProof(NomenclatureProof proof) {
        List<NomenclatureSimpleResponse> nomenclatureResponses = mapNomenclatures(proof.getNomenclatures());

        return new NomenclatureProofResponse(
                proof.getId(),
                proof.getName(),
                nomenclatureResponses
        );
    }

    private List<NomenclatureSimpleResponse> mapNomenclatures(List<Nomenclature> nomenclatures) {
        if (nomenclatures == null || nomenclatures.isEmpty()) {
            return Collections.emptyList();
        }
        return nomenclatures.stream()
                .map(this::toNomenclatureSimpleResponse)
                .toList();
    }

    private NomenclatureSimpleResponse toNomenclatureSimpleResponse(Nomenclature nomenclature) {
        return new NomenclatureSimpleResponse(
                nomenclature.getId(),
                nomenclature.getCode(),
                nomenclature.getName()
        );
    }
}
