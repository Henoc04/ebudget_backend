package com.expertise.ebudget.budget.service;

import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureCategoryRequest;
import com.expertise.ebudget.budget.entity.nomenclature.NomenclatureCategoryResponse;
import com.expertise.ebudget.budget.exception.ResourceNotFoundException;
import com.expertise.ebudget.budget.mapper.NomenclatureCategoryMapper;
import com.expertise.ebudget.budget.repository.NomenclatureCategoryRepository;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@AllArgsConstructor
@Service
public class NomenclatureCategoryService {

    private static final Logger log = LoggerFactory.getLogger(NomenclatureCategoryService.class);

    private final NomenclatureCategoryRepository repository;
    private final NomenclatureCategoryMapper mapper;

    @Transactional
    public Long createNomenclatureCategory(@Valid NomenclatureCategoryRequest request) {
        log.info("Creating nomenclature category with name: {}", request.name());
        Long categoryId = repository.save(mapper.toNomenclatureCategory(request)).getId();
        log.info("Nomenclature category created with ID: {}", categoryId);
        return categoryId;
    }

    @Transactional(readOnly = true)
    public List<NomenclatureCategoryResponse> getAllNomenclatureCategories() {
        log.debug("Fetching all nomenclature categories");
        return repository.findAll().stream()
                .map(mapper::fromNomenclatureCategory)
                .toList();
    }

    @Transactional
    public NomenclatureCategoryResponse updateNomenclatureCategory(@Valid NomenclatureCategoryRequest request) {
        log.info("Updating nomenclature category with ID: {}", request.id());
        var category = repository.findById(request.id())
                .orElseThrow(() -> new ResourceNotFoundException("NomenclatureCategory", request.id()));
        category.setName(request.name());
        repository.save(category);
        log.info("Nomenclature category updated successfully: {}", request.id());
        return mapper.fromNomenclatureCategory(category);
    }

    @Transactional(readOnly = true)
    public NomenclatureCategoryResponse getNomenclatureCategoryById(Long categoryId) {
        log.debug("Fetching nomenclature category with ID: {}", categoryId);
        var category = repository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("NomenclatureCategory", categoryId));
        return mapper.fromNomenclatureCategory(category);
    }

    @Transactional
    public void deleteNomenclatureCategoryById(Long categoryId) {
        log.info("Deleting nomenclature category with ID: {}", categoryId);
        repository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("NomenclatureCategory", categoryId));
        repository.deleteById(categoryId);
        log.info("Nomenclature category deleted successfully: {}", categoryId);
    }
}
