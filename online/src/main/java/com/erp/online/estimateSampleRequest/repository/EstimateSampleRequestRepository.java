package com.erp.online.estimateSampleRequest.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.erp.online.estimateSampleRequest.domain.EstimateSampleRequest;

public interface EstimateSampleRequestRepository extends JpaRepository<EstimateSampleRequest, Long> {

    boolean existsByRequestNo(String requestNo);

    @EntityGraph(attributePaths = {
        "project",
        "supplier",
        "details",
        "details.product"
    })
    Optional<EstimateSampleRequest> findWithDetailsById(Long id);

    @Override 
    @EntityGraph (attributePaths = {"project", "supplier"})
    Page<EstimateSampleRequest> findAll(Pageable pageable);

}
