package com.grocery.productmanagement.dto;

import java.math.BigDecimal;

/**
 * Product returned to API clients. {@code lowStock} is computed by the service
 * using the configured threshold (app.low-stock-threshold).
 */
public record ProductResponse(
        Long productId,
        String productName,
        String category,
        BigDecimal price,
        Integer quantity,
        boolean lowStock) {
}
