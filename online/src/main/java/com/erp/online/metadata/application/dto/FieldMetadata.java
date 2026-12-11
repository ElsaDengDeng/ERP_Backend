package com.erp.online.metadata.application.dto;

/**
 * 画面に表示するField定義。
 *
 * @param fieldKey      Business Dataの項目キー
 * @param label         画面表示名
 * @param dataType      STRING、DATEなどのデータ型
 * @param componentType TEXT、DATEなどの表示Component
 * @param required      必須項目か
 * @param readonly      読み取り専用か
 * @param visible       表示対象か
 * @param formatterType DATE、STATUSなどの表示形式。未指定の場合はnull
 * @param displayOrder  表示順
 */
public record FieldMetadata(
                String fieldKey,
                String label,
                String dataType,
                String componentType,
                boolean required,
                boolean readonly,
                boolean visible,
                String formatterType,
                int displayOrder) {

        public FieldMetadata {
                fieldKey = requireText(fieldKey, "fieldKey");
                label = requireText(label, "label");
                dataType = requireText(dataType, "dataType");
                componentType = requireText(componentType, "componentType");

                if (displayOrder < 0) {
                        throw new IllegalArgumentException(
                                        "displayOrderは0以上である必要があります。"
                                                        + " fieldKey=" + fieldKey
                                                        + ", displayOrder=" + displayOrder);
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