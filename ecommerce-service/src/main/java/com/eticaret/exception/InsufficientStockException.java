package com.eticaret.exception;

public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String productName, int requested, int available) {
        super("Yetersiz stok: " + productName + " (istenen " + requested + ", mevcut " + available + ")");
    }
}
