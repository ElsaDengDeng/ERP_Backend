package com.erp.online.metadata.application.dto;

import java.util.Set;

public record LayoutNodeMetadata(
                String nodeType,
                String key,
                String parentKey,
                int displayOrder,
                String label,
                String fieldKey,
                String dataPath,
                boolean visible,
                boolean readonly,
                String componentType) {

        private static final Set<String> SUPPORTED_NODE_TYPES = Set.of("ROOT", "TAB", "SECTION", "GRID", "FIELD");

        public LayoutNodeMetadata {
                nodeType = requireText(nodeType, "nodeType");
                key = requireText(key, "key");
                componentType = requireText(componentType, "componentType");

                if (!SUPPORTED_NODE_TYPES.contains(nodeType)) {
                        throw new IllegalArgumentException(
                                        "未対応のnodeTypeです。"
                                                        + " key=" + key
                                                        + ", nodeType=" + nodeType);
                }

                if (displayOrder < 0) {
                        throw new IllegalArgumentException(
                                        "displayOrderは0以上である必要があります。"
                                                        + " key=" + key
                                                        + ", displayOrder=" + displayOrder);
                }

                if ("ROOT".equals(nodeType) && parentKey != null) {
                        throw new IllegalArgumentException(
                                        "ROOT NodeにparentKeyは指定できません。"
                                                        + " key=" + key);
                }

                if (!"ROOT".equals(nodeType)
                                && (parentKey == null || parentKey.isBlank())) {

                        throw new IllegalArgumentException(
                                        "ROOT以外のNodeにはparentKeyが必要です。"
                                                        + " key=" + key);
                }

                if ("FIELD".equals(nodeType)
                                && (fieldKey == null || fieldKey.isBlank())) {

                        throw new IllegalArgumentException(
                                        "FIELD NodeにはfieldKeyが必要です。"
                                                        + " key=" + key);
                }

                if (!"FIELD".equals(nodeType)
                                && fieldKey != null
                                && !fieldKey.isBlank()) {

                        throw new IllegalArgumentException(
                                        "FIELD以外のNodeにfieldKeyは指定できません。"
                                                        + " key=" + key);
                }
        }

        private static String requireText(
                        String value,
                        String propertyName) {

                if (value == null || value.isBlank()) {
                        throw new IllegalArgumentException(
                                        propertyName + "は必須です。");
                }

                return value;
        }
}
