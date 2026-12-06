package com.grocery.productmanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.grocery.productmanagement.dto.ProductRequest;
import com.grocery.productmanagement.dto.ProductResponse;
import com.grocery.productmanagement.exception.InvalidProductException;
import com.grocery.productmanagement.model.Product;
import com.grocery.productmanagement.repository.ProductRepository;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository repository;

    private ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(repository, 10);
    }

    private ProductRequest request(String name, String category, String price, Integer qty) {
        ProductRequest r = new ProductRequest();
        r.setProductName(name);
        r.setCategory(category);
        r.setPrice(price == null ? null : new BigDecimal(price));
        r.setQuantity(qty);
        return r;
    }

    @Test
    void createRejectsZeroPrice() {
        assertThrows(InvalidProductException.class,
                () -> service.createProduct(request("Milk", "Dairy", "0.00", 5)));
        verify(repository, never()).save(any());
    }

    @Test
    void createRejectsNegativePrice() {
        assertThrows(InvalidProductException.class,
                () -> service.createProduct(request("Milk", "Dairy", "-1.00", 5)));
    }

    @Test
    void createRejectsNegativeQuantity() {
        assertThrows(InvalidProductException.class,
                () -> service.createProduct(request("Milk", "Dairy", "10.00", -1)));
    }

    @Test
    void createRejectsCategoryNotOnTheList() {
        assertThrows(InvalidProductException.class,
                () -> service.createProduct(request("Phone", "Electronics", "10.00", 5)));
        verify(repository, never()).save(any());
    }

    @Test
    void createAcceptsZeroQuantityAndFlagsLowStock() {
        when(repository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setProductId(1L);
            return p;
        });
        ProductResponse response = service.createProduct(request("  Milk ", " Dairy ", "10.50", 0));
        assertEquals("Milk", response.productName());
        assertEquals("Dairy", response.category());
        assertEquals(0, response.quantity());
        assertTrue(response.lowStock());
    }

    @Test
    void lowStockUsesThreshold() {
        assertTrue(service.isLowStock(9));
        assertFalse(service.isLowStock(10));
    }

    @Test
    void topStockRejectsInvalidLimit() {
        assertThrows(InvalidProductException.class, () -> service.getTopStockProducts(0));
        assertThrows(InvalidProductException.class, () -> service.getTopStockProducts(101));
    }

    @Test
    void minPriceRejectsNegative() {
        assertThrows(InvalidProductException.class,
                () -> service.getProductsByMinPrice(new BigDecimal("-5")));
    }

    @Test
    void categoryRejectsBlank() {
        assertThrows(InvalidProductException.class, () -> service.getProductsByCategory("  "));
    }
}
