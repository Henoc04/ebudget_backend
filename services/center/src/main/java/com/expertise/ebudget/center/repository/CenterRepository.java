package com.expertise.ebudget.center.repository;

import com.expertise.ebudget.center.entity.Center;
import com.expertise.ebudget.center.entity.StructureType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CenterRepository extends JpaRepository<Center, Long> {

    List<Center> findByCreatedBy(String createdBy);

    Optional<Center> findByIdAndCreatedBy(Long id, String createdBy);

    boolean existsByIdAndCreatedBy(Long id, String createdBy);

    List<Center> findByRegionId(Long regionId);

    List<Center> findByType(StructureType type);

    List<Center> findByRegionIdAndType(Long regionId, StructureType type);
}
