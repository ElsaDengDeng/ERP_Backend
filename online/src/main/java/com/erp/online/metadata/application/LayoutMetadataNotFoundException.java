package com.erp.online.metadata.application;

public class LayoutMetadataNotFoundException extends RuntimeException {
    public LayoutMetadataNotFoundException(String layoutKey) {
        super("Layout Metadataが存在しません: " + layoutKey);
    }
}
