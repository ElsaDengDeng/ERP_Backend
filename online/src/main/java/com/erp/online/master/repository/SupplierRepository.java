package com.erp.online.master.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.erp.online.master.domain.Supplier;

public interface SupplierRepository extends JpaRepository<Supplier, Long> {

    List<Supplier> findByActiveTrueOrderByCodeAscIdAsc();
}
