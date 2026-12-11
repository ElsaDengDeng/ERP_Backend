package com.erp.online.master.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.erp.online.master.domain.Product;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByActiveTrueOrderByCodeAscIdAsc();

    
}
