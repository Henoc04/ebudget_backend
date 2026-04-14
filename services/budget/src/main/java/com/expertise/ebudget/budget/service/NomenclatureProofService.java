package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.nomenclature.Nomenclature;
import com.expertise.ebudget.budget.entity.proof.NomenclatureProof;
import com.expertise.ebudget.budget.entity.proof.NomenclatureProofRequest;
import com.expertise.ebudget.budget.entity.proof.NomenclatureProofResponse;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.mapper.NomenclatureProofMapper;
import com.expertise.ebudget.budget.repository.NomenclatureProofRepository;
import com.expertise.ebudget.budget.repository.NomenclatureRepository;
import com.expertise.ebudget.common.security.annotation.Auditable;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class NomenclatureProofService {

    private static final Logger log = LoggerFactory.getLogger(NomenclatureProofService.class);

    private final NomenclatureProofRepository repository;
    private final NomenclatureRepository nomenclatureRepository;
    private final NomenclatureProofMapper mapper;

    @PersistenceContext
    private EntityManager entityManager;

    public NomenclatureProofService(NomenclatureProofRepository repository,
                                   NomenclatureRepository nomenclatureRepository,
                                   NomenclatureProofMapper mapper) {
        this.repository = repository;
        this.nomenclatureRepository = nomenclatureRepository;
        this.mapper = mapper;
    }

    @Transactional
    @Auditable(action = "CREATE", resource = "NOMENCLATURE_PROOF", logRequest = true, description = "Create nomenclature proof")
    public Long createNomenclatureProof(@Valid NomenclatureProofRequest request) {
        log.info("Creating nomenclature proof with name: {}", request.name());

        var proof = mapper.toNomenclatureProof(request);

        // First save to generate ID
        proof = repository.save(proof);
        entityManager.flush(); // Force persistence
        log.debug("Proof saved with ID: {}", proof.getId());

        // Then attach nomenclatures and save again to persist the relationship
        List<Nomenclature> nomenclatures = findNomenclaturesByIds(request.nomenclatureIds());
        if (!nomenclatures.isEmpty()) {
            log.debug("Attaching {} nomenclature(s) to proof", nomenclatures.size());
            proof.setNomenclatures(nomenclatures);
            proof = repository.save(proof);
            entityManager.flush(); // Force persistence of the relationship

            // Verify the relationship was persisted
            proof = repository.findById(proof.getId()).orElseThrow();
            int actualCount = proof.getNomenclatures() != null ? proof.getNomenclatures().size() : 0;
            log.debug("Relationship persisted for {} nomenclature(s) - Verification: {} linked",
                      nomenclatures.size(), actualCount);

            if (actualCount == 0) {
                log.error("WARNING: No nomenclatures were actually linked to proof {}!", proof.getId());
            }
        }

        log.info("Nomenclature proof created with ID: {} and assigned to {} nomenclature(s)",
                proof.getId(), nomenclatures != null ? nomenclatures.size() : 0);
        return proof.getId();
    }

    @Transactional(readOnly = true)
    public List<NomenclatureProofResponse> getAllNomenclatureProofs() {
        log.debug("Fetching all nomenclature proofs");
        return repository.findAll().stream()
                .map(mapper::fromNomenclatureProof)
                .toList();
    }

    @Transactional(readOnly = true)
    public NomenclatureProofResponse getNomenclatureProofById(Long nomenclatureProofId) {
        log.debug("Fetching nomenclature proof with ID: {}", nomenclatureProofId);
        var proof = findProofById(nomenclatureProofId);
        return mapper.fromNomenclatureProof(proof);
    }

    @Transactional
    @Auditable(action = "UPDATE", resource = "NOMENCLATURE_PROOF", logRequest = true, description = "Update nomenclature proof")
    public NomenclatureProofResponse updateNomenclatureProof(@Valid NomenclatureProofRequest request) {
        log.info("Updating nomenclature proof with ID: {}", request.id());

        var proof = findProofById(request.id());
        proof.setName(request.name());

        // Update nomenclature associations
        List<Nomenclature> nomenclatures = findNomenclaturesByIds(request.nomenclatureIds());

        // Clear existing relationships
        proof.clearNomenclatures();
        repository.save(proof);
        entityManager.flush(); // Force clearing of relationships

        // Add new relationships
        proof.setNomenclatures(nomenclatures);
        proof = repository.save(proof);
        entityManager.flush(); // Force persistence of new relationships

        log.info("Nomenclature proof updated successfully: {} with {} nomenclature(s)",
                request.id(), nomenclatures.size());
        return mapper.fromNomenclatureProof(proof);
    }

    @Transactional
    @Auditable(action = "DELETE", resource = "NOMENCLATURE_PROOF", description = "Delete nomenclature proof")
    public void deleteNomenclatureProofById(Long nomenclatureProofId) {
        log.info("Deleting nomenclature proof with ID: {}", nomenclatureProofId);
        var proof = findProofById(nomenclatureProofId);
        proof.clearNomenclatures();
        repository.delete(proof);
        log.info("Nomenclature proof deleted successfully: {}", nomenclatureProofId);
    }

    @Transactional(readOnly = true)
    public List<NomenclatureProofResponse> getProofsByNomenclatureId(Long nomenclatureId) {
        log.debug("Fetching proofs for nomenclature ID: {}", nomenclatureId);
        Nomenclature nomenclature = nomenclatureRepository.findById(nomenclatureId)
                .orElseThrow(() -> new ResourceNotFoundException("Nomenclature", nomenclatureId));

        return repository.findByNomenclaturesContaining(nomenclature).stream()
                .map(mapper::fromNomenclatureProof)
                .toList();
    }

    private NomenclatureProof findProofById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("NomenclatureProof", id));
    }

    private List<Nomenclature> findNomenclaturesByIds(List<Long> nomenclatureIds) {
        if (nomenclatureIds == null || nomenclatureIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<Nomenclature> nomenclatures = new ArrayList<>();
        for (Long id : nomenclatureIds) {
            Nomenclature nomenclature = nomenclatureRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Nomenclature", id));
            nomenclatures.add(nomenclature);
        }
        return nomenclatures;
    }
}
