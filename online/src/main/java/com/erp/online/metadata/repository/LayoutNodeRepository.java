package com.erp.online.metadata.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.erp.online.metadata.domain.LayoutNode;

public interface LayoutNodeRepository extends JpaRepository<LayoutNode, Long> {

    @Query("""
            select node
            from LayoutNode node
            left join fetch node.parent
            where node.layoutDefinition.id = :layoutDefinitionId
                and node.active = true
            order by node.displayOrder asc, node.id asc
            """)
    List<LayoutNode> findActiveNodes(@Param("layoutDefinitionId") Long layoutDefinitionId);
}
