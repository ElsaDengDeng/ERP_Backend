package com.erp.online.metadata.application.dto;

public record LayoutDefinitionMetadata(
                String layoutKey,
                int version,
                String businessType,
                String name) {

        public LayoutDefinitionMetadata {
                layoutKey = requireText(layoutKey, "layoutKey");
                businessType = requireText(businessType, "businessType");
                name = requireText(name, "name");

                if (version <= 0) {
                        throw new IllegalArgumentException(
                                        "versionは1以上である必要があります。"
                                                        + " layoutKey=" + layoutKey
                                                        + ", version=" + version);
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
