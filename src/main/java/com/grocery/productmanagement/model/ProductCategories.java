package com.grocery.productmanagement.model;

import java.util.List;
import java.util.Optional;

/**
 * The fixed list of grocery categories a product can belong to.
 * The frontend loads this list for its dropdown menus and the service
 * rejects any category that is not on it.
 */
public final class ProductCategories {

    public static final List<String> ALL = List.of(
            "Bakery",
            "Beverages",
            "Dairy",
            "Fruits",
            "Grains",
            "Oils",
            "Pulses",
            "Snacks",
            "Spices",
            "Vegetables");

    private ProductCategories() {
    }

    /** Returns the listed spelling of a category (ignoring case and outer spaces), if it is on the list. */
    public static Optional<String> canonical(String category) {
        if (category == null) {
            return Optional.empty();
        }
        String trimmed = category.trim();
        return ALL.stream().filter(c -> c.equalsIgnoreCase(trimmed)).findFirst();
    }
}
