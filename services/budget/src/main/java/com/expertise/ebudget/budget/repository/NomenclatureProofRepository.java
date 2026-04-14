package com.expertise.ebudget.budget.repository;

import com.expertise.ebudget.budget.entity.nomenclature.Nomenclature;
import com.expertise.ebudget.budget.entity.proof.NomenclatureProof;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface NomenclatureProofRepository extends JpaRepository<NomenclatureProof, Long> {

    /**
     * Find all proofs associated with a specific nomenclature
     */
    List<NomenclatureProof> findByNomenclaturesContaining(Nomenclature nomenclature);

    /**
     * Find a proof by ID with its nomenclatures collection eagerly fetched.
     * This avoids lazy loading issues when modifying the collection.
     */
    @Query("SELECT p FROM NomenclatureProof p LEFT JOIN FETCH p.nomenclatures WHERE p.id = :id")
    Optional<NomenclatureProof> findByIdWithNomenclatures(@Param("id") Long id);

    /**
     * Find all proofs with their nomenclatures collection eagerly fetched.
     */
    @Query("SELECT DISTINCT p FROM NomenclatureProof p LEFT JOIN FETCH p.nomenclatures")
    List<NomenclatureProof> findAllWithNomenclatures();
}
