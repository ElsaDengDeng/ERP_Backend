package com.erp.online.metadata.application.dto;

import java.util.List;

public record LayoutMetadataResponse(
        LayoutDefinitionMetadata definition,
        List<LayoutNodeMetadata> nodes,
        List<FieldMetadata> fields) {
}
