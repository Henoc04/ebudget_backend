package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.nomenclature.Category;
import com.expertise.ebudget.budget.entity.nomenclature.Nomenclature;
import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureRequest;
import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureResponse;
import com.expertise.ebudget.budget.entity.proof.NomenclatureProof;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.mapper.NomenclatureMapper;
import com.expertise.ebudget.budget.repository.NomenclatureCategoryRepository;
import com.expertise.ebudget.budget.repository.NomenclatureProofRepository;
import com.expertise.ebudget.budget.repository.NomenclatureRepository;
import com.expertise.ebudget.common.security.annotation.Auditable;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
@Service
public class NomenclatureService {

    private static final Logger log = LoggerFactory.getLogger(NomenclatureService.class);

    private final NomenclatureRepository repository;
    private final NomenclatureCategoryRepository nomenclatureCategoryRepository;
    private final NomenclatureProofRepository nomenclatureProofRepository;
    private final NomenclatureMapper mapper;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional
    public Long createNomenclature(@Valid NomenclatureRequest request) {
        log.info("Creating nomenclature with name: {}, proofIds: {}", request.name(), request.proofIds());

        var category = findCategoryById(request.categoryId());

        var nomenclature = mapper.toNomenclature(request);
        nomenclature.setCategory(category);

        // Save nomenclature first
        Nomenclature savedNomenclature = repository.saveAndFlush(nomenclature);
        log.info("Nomenclature created with ID: {}", savedNomenclature.getId());

        // Link proofs to nomenclature
        if (request.proofIds() != null && !request.proofIds().isEmpty()) {
            linkProofsToNomenclature(savedNomenclature, request.proofIds());
        }

        return savedNomenclature.getId();
    }

    @Transactional(readOnly = true)
    public List<NomenclatureResponse> getAllNomenclatures() {
        log.debug("Fetching all nomenclatures");
        return repository.findAll().stream()
                .map(mapper::fromNomenclature)
                .toList();
    }

    @Transactional(readOnly = true)
    public NomenclatureResponse getNomenclatureById(Long nomenclatureId) {
        log.debug("Fetching nomenclature with ID: {}", nomenclatureId);
        var nomenclature = findNomenclatureById(nomenclatureId);
        return mapper.fromNomenclature(nomenclature);
    }

    @Transactional
    @Auditable(action = "UPDATE", resource = "NOMENCLATURE", logRequest = true, description = "Update existing nomenclature")
    public NomenclatureResponse updateNomenclature(@Valid NomenclatureRequest request) {
        log.info("Updating nomenclature with ID: {}, proofIds: {}", request.id(), request.proofIds());
        var nomenclature = findNomenclatureById(request.id());
        var category = findCategoryById(request.categoryId());

        nomenclature.setCode(request.code());
        nomenclature.setName(request.name());
        nomenclature.setDescription(request.description());
        nomenclature.setCategory(category);

        repository.saveAndFlush(nomenclature);

        // Update proofs linkage
        updateProofsLinkage(nomenclature, request.proofIds());

        // Refresh nomenclature to get updated proofs
        entityManager.refresh(nomenclature);

        log.info("Nomenclature updated successfully: {}", request.id());
        return mapper.fromNomenclature(nomenclature);
    }

    @Transactional
    public void deleteNomenclatureById(Long nomenclatureId) {
        log.info("Deleting nomenclature with ID: {}", nomenclatureId);
        Nomenclature nomenclature = findNomenclatureById(nomenclatureId);

        // Remove nomenclature from all associated proofs
        List<NomenclatureProof> associatedProofs = nomenclatureProofRepository.findByNomenclaturesContaining(nomenclature);
        for (NomenclatureProof proof : associatedProofs) {
            // Reload with fetch join to ensure collection is initialized
            NomenclatureProof loadedProof = nomenclatureProofRepository.findByIdWithNomenclatures(proof.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("NomenclatureProof", proof.getId()));
            loadedProof.getNomenclatures().remove(nomenclature);
            nomenclatureProofRepository.saveAndFlush(loadedProof);
            log.info("Unlinked proof {} from nomenclature {}", proof.getId(), nomenclatureId);
        }

        repository.deleteById(nomenclatureId);
        log.info("Nomenclature deleted successfully: {}", nomenclatureId);
    }

    @Transactional(readOnly = true)
    public List<NomenclatureResponse> getNomenclaturesByCategory(Long categoryId) {
        log.debug("Fetching nomenclatures for category ID: {}", categoryId);
        findCategoryById(categoryId);
        return repository.findByCategoryId(categoryId).stream()
                .map(mapper::fromNomenclature)
                .toList();
    }

    /**
     * Link proofs to a nomenclature.
     * The owning side of the ManyToMany relationship is NomenclatureProof.
     */
    private void linkProofsToNomenclature(Nomenclature nomenclature, List<Long> proofIds) {
        log.info("Linking {} proofs to nomenclature {}", proofIds.size(), nomenclature.getId());

        for (Long proofId : proofIds) {
            // Use fetch join to load the proof with its nomenclatures collection initialized
            NomenclatureProof proof = nomenclatureProofRepository.findByIdWithNomenclatures(proofId)
                    .orElseThrow(() -> new ResourceNotFoundException("NomenclatureProof", proofId));

            log.info("Proof {} loaded with {} existing nomenclatures", proofId, proof.getNomenclatures().size());

            // Add nomenclature to proof (owning side)
            if (!proof.getNomenclatures().contains(nomenclature)) {
                proof.getNomenclatures().add(nomenclature);
                NomenclatureProof savedProof = nomenclatureProofRepository.saveAndFlush(proof);
                log.info("Linked proof {} to nomenclature {}. Proof now has {} nomenclatures",
                        proofId, nomenclature.getId(), savedProof.getNomenclatures().size());
            } else {
                log.info("Link between proof {} and nomenclature {} already exists", proofId, nomenclature.getId());
            }
        }
    }

    /**
     * Update proofs linkage for a nomenclature.
     */
    private void updateProofsLinkage(Nomenclature nomenclature, List<Long> newProofIds) {
        List<Long> safeNewProofIds = newProofIds != null ? newProofIds : new ArrayList<>();

        // Get current proofs
        List<NomenclatureProof> currentProofs = nomenclatureProofRepository.findByNomenclaturesContaining(nomenclature);
        log.info("Current proofs for nomenclature {}: {}", nomenclature.getId(),
                currentProofs.stream().map(NomenclatureProof::getId).toList());

        // Remove nomenclature from proofs that are no longer associated
        for (NomenclatureProof proof : currentProofs) {
            if (!safeNewProofIds.contains(proof.getId())) {
                // Reload with fetch join to ensure collection is initialized
                NomenclatureProof loadedProof = nomenclatureProofRepository.findByIdWithNomenclatures(proof.getId())
                        .orElseThrow(() -> new ResourceNotFoundException("NomenclatureProof", proof.getId()));
                loadedProof.getNomenclatures().remove(nomenclature);
                nomenclatureProofRepository.saveAndFlush(loadedProof);
                log.info("Unlinked proof {} from nomenclature {}", proof.getId(), nomenclature.getId());
            }
        }

        // Add nomenclature to new proofs
        for (Long proofId : safeNewProofIds) {
            // Use fetch join to load the proof with its nomenclatures collection initialized
            NomenclatureProof proof = nomenclatureProofRepository.findByIdWithNomenclatures(proofId)
                    .orElseThrow(() -> new ResourceNotFoundException("NomenclatureProof", proofId));

            if (!proof.getNomenclatures().contains(nomenclature)) {
                proof.getNomenclatures().add(nomenclature);
                nomenclatureProofRepository.saveAndFlush(proof);
                log.info("Linked proof {} to nomenclature {}", proofId, nomenclature.getId());
            }
        }
    }

    private Nomenclature findNomenclatureById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nomenclature", id));
    }

    private Category findCategoryById(Long id) {
        return nomenclatureCategoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("NomenclatureCategory", id));
    }
}
