package com.erp.online.master.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.erp.online.master.domain.Factory;

public interface FactoryRepository extends JpaRepository<Factory, Long> {

    List<Factory> findByActiveTrueOrderByNameAsc();

}
