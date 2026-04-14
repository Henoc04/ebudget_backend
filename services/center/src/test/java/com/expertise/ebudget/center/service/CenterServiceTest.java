package com.expertise.ebudget.center.service;

import com.expertise.ebudget.center.entity.Center;
import com.expertise.ebudget.center.entity.CenterRequest;
import com.expertise.ebudget.center.entity.CenterResponse;
import com.expertise.ebudget.center.exception.ResourceNotFoundException;
import com.expertise.ebudget.center.mapper.CenterMapper;
import com.expertise.ebudget.center.repository.CenterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CenterServiceTest {

    @Mock
    private CenterRepository repository;

    @Mock
    private CenterMapper mapper;

    @InjectMocks
    private CenterService centerService;

    private Center center;
    private CenterRequest centerRequest;
    private CenterResponse centerResponse;

    @BeforeEach
    void setUp() {
        center = Center.builder()
                .id(1L)
                .name("Test Center")
                .location("Test Location")
                .manager("Test Manager")
                .amount(BigDecimal.valueOf(10000))
                .iban("FR7612345678901234567890123")
                .build();

        centerRequest = new CenterRequest(1L, "Test Center", "Test Location", "Test Manager", BigDecimal.valueOf(10000), "FR7612345678901234567890123", null, null, null);

        centerResponse = new CenterResponse(1L, "Test Center", "Test Location", "Test Manager", BigDecimal.valueOf(10000), "FR7612345678901234567890123", null, null, null, null);
    }

    @Test
    @DisplayName("Should create center successfully")
    void shouldCreateCenterSuccessfully() {
        when(mapper.toCenter(any(CenterRequest.class), any())).thenReturn(center);
        when(repository.save(any(Center.class))).thenReturn(center);

        Long result = centerService.createCenter(centerRequest);

        assertThat(result).isEqualTo(1L);
        verify(repository).save(any(Center.class));
    }

    @Test
    @DisplayName("Should get all centers")
    void shouldGetAllCenters() {
        List<Center> centers = Arrays.asList(center);
        when(repository.findAll()).thenReturn(centers);
        when(mapper.fromCenter(center)).thenReturn(centerResponse);

        List<CenterResponse> result = centerService.getAllCenters();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(1L);
        verify(repository).findAll();
    }

    @Test
    @DisplayName("Should get center by ID")
    void shouldGetCenterById() {
        when(repository.findById(1L)).thenReturn(Optional.of(center));
        when(mapper.fromCenter(center)).thenReturn(centerResponse);

        CenterResponse result = centerService.getCenter(1L);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(1L);
        verify(repository).findById(1L);
    }

    @Test
    @DisplayName("Should throw exception when center not found by ID")
    void shouldThrowExceptionWhenCenterNotFoundById() {
        when(repository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> centerService.getCenter(1L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Center not found with ID: 1");
    }

    @Test
    @DisplayName("Should update center successfully")
    void shouldUpdateCenterSuccessfully() {
        when(repository.findById(1L)).thenReturn(Optional.of(center));
        when(repository.save(any(Center.class))).thenReturn(center);
        when(mapper.fromCenter(center)).thenReturn(centerResponse);

        CenterResponse result = centerService.update(centerRequest);

        assertThat(result).isNotNull();
        verify(repository).findById(1L);
        verify(repository).save(any(Center.class));
    }

    @Test
    @DisplayName("Should delete center successfully")
    void shouldDeleteCenterSuccessfully() {
        when(repository.findById(1L)).thenReturn(Optional.of(center));
        doNothing().when(repository).deleteById(1L);

        centerService.deleteCenterById(1L);

        verify(repository).deleteById(1L);
    }
}
