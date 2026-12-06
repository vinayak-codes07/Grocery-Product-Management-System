package com.grocery.productmanagement.controller;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.grocery.productmanagement.dto.ProductRequest;
import com.grocery.productmanagement.dto.ProductResponse;
import com.grocery.productmanagement.service.ProductService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // ------------------------------------------------------------------ CRUD

    @GetMapping
    public List<ProductResponse> getAll(@RequestParam(defaultValue = "id") String sort) {
        return productService.getAllProducts(sort);
    }

    /** GET /api/v1/products/categories : the fixed list used by the dropdown menus. */
    @GetMapping("/categories")
    public List<String> getCategories() {
        return productService.getCategories();
    }

    @GetMapping("/{id}")
    public ProductResponse getById(@PathVariable Long id) {
        return productService.getProductById(id);
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = productService.createProduct(request);
        return ResponseEntity.created(URI.create("/api/v1/products/" + created.productId())).body(created);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return productService.updateProduct(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    // --------------------------------------------------------------- Reports

    /** GET /api/v1/products/reports/price?minPrice=50 */
    @GetMapping("/reports/price")
    public List<ProductResponse> reportByPrice(@RequestParam BigDecimal minPrice) {
        return productService.getProductsByMinPrice(minPrice);
    }

    /** GET /api/v1/products/reports/category?category=Dairy */
    @GetMapping("/reports/category")
    public List<ProductResponse> reportByCategory(@RequestParam String category) {
        return productService.getProductsByCategory(category);
    }

    /** GET /api/v1/products/reports/top-stock?limit=5 */
    @GetMapping("/reports/top-stock")
    public List<ProductResponse> reportTopStock(@RequestParam(defaultValue = "5") int limit) {
        return productService.getTopStockProducts(limit);
    }
}
