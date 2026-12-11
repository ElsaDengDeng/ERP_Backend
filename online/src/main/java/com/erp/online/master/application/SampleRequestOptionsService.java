package com.erp.online.master.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.erp.online.master.application.dto.SampleRequestOptionsResponse;
import com.erp.online.master.repository.ProductRepository;
import com.erp.online.master.repository.SupplierRepository;

@Service
public class SampleRequestOptionsService {

    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;

    public SampleRequestOptionsService(SupplierRepository supplierRepository, ProductRepository productRepository) {
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public SampleRequestOptionsResponse getOptions() {
        var suppliers = supplierRepository.findByActiveTrueOrderByCodeAscIdAsc().stream()
                .map(supplier -> new SampleRequestOptionsResponse.suppliers(supplier.getId(), supplier.getCode(),
                        supplier.getName()))
                .toList();
        var products = productRepository.findByActiveTrueOrderByCodeAscIdAsc().stream()
                .map(product -> new SampleRequestOptionsResponse.products(product.getId(), product.getCode(),
                        product.getName(), product.getDefaultUnitCode()))
                .toList();
        
        return new SampleRequestOptionsResponse(suppliers, products);
    }
}
