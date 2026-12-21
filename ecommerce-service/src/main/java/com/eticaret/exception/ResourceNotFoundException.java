package com.eticaret.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String resource, Object id) {
        super(resource + " bulunamadı: " + id);
    }
}
