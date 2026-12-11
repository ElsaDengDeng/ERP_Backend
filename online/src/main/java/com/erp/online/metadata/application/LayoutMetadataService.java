package com.erp.online.metadata.application;

import com.erp.online.metadata.application.dto.FieldMetadata;
import com.erp.online.metadata.application.dto.LayoutDefinitionMetadata;
import com.erp.online.metadata.application.dto.LayoutMetadataResponse;
import com.erp.online.metadata.application.dto.LayoutNodeMetadata;
import com.erp.online.metadata.domain.FieldDefinition;
import com.erp.online.metadata.domain.LayoutDefinition;
import com.erp.online.metadata.domain.LayoutNode;
import com.erp.online.metadata.repository.FieldDefinitionRepository;
import com.erp.online.metadata.repository.LayoutDefinitionRepository;
import com.erp.online.metadata.repository.LayoutNodeRepository;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class LayoutMetadataService {

        private final LayoutDefinitionRepository layoutDefinitionRepository;
        private final LayoutNodeRepository layoutNodeRepository;
        private final FieldDefinitionRepository fieldDefinitionRepository;
        private final ObjectMapper objectMapper;

        public LayoutMetadataService(
                        LayoutDefinitionRepository layoutDefinitionRepository,
                        LayoutNodeRepository layoutNodeRepository,
                        FieldDefinitionRepository fieldDefinitionRepository,
                        ObjectMapper objectMapper) {
                this.layoutDefinitionRepository = layoutDefinitionRepository;
                this.layoutNodeRepository = layoutNodeRepository;
                this.fieldDefinitionRepository = fieldDefinitionRepository;
                this.objectMapper = objectMapper;
        }

        @Transactional(readOnly = true)
        public LayoutMetadataResponse findByLayoutKey(String layoutKey) {
                if (!StringUtils.hasText(layoutKey)) {
                        throw new IllegalArgumentException("layoutKeyは必須です。");
                }

                LayoutDefinition definition = layoutDefinitionRepository
                                .findFirstByLayoutCodeAndActiveTrueOrderByVersionNoDesc(layoutKey)
                                .orElseThrow(() -> new LayoutMetadataNotFoundException(layoutKey));

                List<LayoutNode> nodeEntities = layoutNodeRepository.findActiveNodes(definition.getId());

                List<FieldDefinition> fieldEntities = fieldDefinitionRepository
                                .findByLayoutDefinitionId(definition.getId());

                validate(definition, nodeEntities, fieldEntities);
                return new LayoutMetadataResponse(
                                toDefinitionMetadata(definition),
                                nodeEntities.stream().map(this::toNodeMetadata).toList(),
                                fieldEntities.stream().map(this::toFieldMetadata).toList());
        }

        private LayoutDefinitionMetadata toDefinitionMetadata(LayoutDefinition entity) {
                return new LayoutDefinitionMetadata(
                                entity.getLayoutCode(),
                                entity.getVersionNo(),
                                entity.getBusinessType(),
                                entity.getLayoutName());
        }

        private LayoutNodeMetadata toNodeMetadata(LayoutNode entity) {
                LayoutNodeProperties properties = readProperties(
                                entity.getProperties(),
                                LayoutNodeProperties.class,
                                "LayoutNode",
                                entity.getId());
                return new LayoutNodeMetadata(
                                entity.getNodeType(),
                                entity.getKey(),
                                entity.getParent() == null ? null : entity.getParent().getKey(),
                                entity.getDisplayOrder(),
                                properties.label(),
                                properties.fieldKey(),
                                properties.dataPath(),
                                requiredBoolean(properties.visible(), "visible", entity.getId()),
                                requiredBoolean(properties.readonly(), "readonly", entity.getId()),
                                requiredText(properties.componentType(), "componentType", entity.getId()));
        }

        private FieldMetadata toFieldMetadata(FieldDefinition entity) {
                FieldProperties properties = readProperties(
                                entity.getProperties(),
                                FieldProperties.class,
                                "FieldDefinition",
                                entity.getId());

                String formatterType = "NONE".equals(entity.getHighlightType()) ? null : entity.getHighlightType();
                return new FieldMetadata(
                                entity.getFieldKey(),
                                entity.getFieldName(),
                                entity.getDataType(),
                                requiredText(properties.componentType(), "componentType", entity.getId()),
                                requiredBoolean(properties.required(), "required", entity.getId()),
                                requiredBoolean(properties.readonly(), "readonly", entity.getId()),
                                Boolean.TRUE.equals(entity.getVisible()),
                                formatterType,
                                entity.getDisplayOrder());
        }

        private <T> T readProperties(String json,
                        Class<T> type,
                        String metadataType,
                        Long metadataId) {
                if (!StringUtils.hasText(json)) {
                        throw new IllegalStateException(
                                        metadataType
                                                        + "のPropertiesがありません。id="
                                                        + metadataId);
                }
                try {
                        return objectMapper.readValue(json, type);
                } catch (JacksonException exception) {
                        throw new IllegalStateException(
                                        metadataType
                                                        + "のProperties JSONが不正です。id="
                                                        + metadataId,
                                        exception);
                }
        }

        private Boolean requiredBoolean(
                        Boolean value,
                        String propertyName,
                        Long metadataId) {
                if (value == null) {
                        throw new IllegalStateException(
                                        "必須Metadata Propertyがありません。"
                                                        + " property=" + propertyName
                                                        + ", id=" + metadataId);
                }
                return value;

        }

        private String requiredText(
                        String value,
                        String propertyName,
                        Long metadataId) {
                if (!StringUtils.hasText(value)) {
                        throw new IllegalStateException(
                                        "必須Metadata Propertyがありません。"
                                                        + " property=" + propertyName
                                                        + ", id=" + metadataId);
                }

                return value;

        }

        private void validate(
                        LayoutDefinition definition,
                        List<LayoutNode> nodes,
                        List<FieldDefinition> fields) {
                long rootCount = nodes.stream()
                                .filter(node -> "ROOT".equals(node.getNodeType()))
                                .filter(node -> node.getParent() == null)
                                .count();
                if (rootCount != 1) {
                        throw new IllegalStateException(
                                        "Layout MetadataにはROOT Nodeが1件必要です。"
                                                        + " layoutKey="
                                                        + definition.getLayoutCode());
                }

                if (nodes.isEmpty()) {
                        throw new IllegalStateException(
                                        "Layout Nodeが登録されていません。"
                                                        + " layoutKey="
                                                        + definition.getLayoutCode());
                }

                if (fields.isEmpty()) {
                        throw new IllegalStateException(
                                        "Field Definitionが登録されていません。"
                                                        + " layoutKey="
                                                        + definition.getLayoutCode());
                }
        }

        private record LayoutNodeProperties(
                        String label,
                        String fieldKey,
                        String dataPath,
                        Boolean visible,
                        Boolean readonly,
                        String componentType) {
        }

        private record FieldProperties(
                        Boolean required,
                        Boolean readonly,
                        String componentType,
                        String formatterType,
                        String fieldKey) {
        }
}
