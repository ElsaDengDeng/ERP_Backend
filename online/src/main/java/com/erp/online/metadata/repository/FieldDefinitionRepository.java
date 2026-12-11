package com.erp.online.metadata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.erp.online.metadata.domain.FieldDefinition;

public interface FieldDefinitionRepository extends JpaRepository<FieldDefinition, Long> {
    @Query (
        """
            select field
            from FieldDefinition field
            left join fetch field.layoutNode
            where field.layoutDefinition.id = :layoutDefinitionId
            order by field.displayOrder asc, field.id asc
        """
    )
    List<FieldDefinition> findByLayoutDefinitionId(@Param("layoutDefinitionId") Long layoutDefinitionId);
}
