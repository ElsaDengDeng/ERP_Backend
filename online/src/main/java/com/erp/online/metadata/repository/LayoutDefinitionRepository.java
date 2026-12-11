package com.erp.online.metadata.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.erp.online.metadata.domain.LayoutDefinition;

public interface LayoutDefinitionRepository extends JpaRepository<LayoutDefinition, Long> {
    Optional<LayoutDefinition> findFirstByLayoutCodeAndActiveTrueOrderByVersionNoDesc(String layoutCode);
}
