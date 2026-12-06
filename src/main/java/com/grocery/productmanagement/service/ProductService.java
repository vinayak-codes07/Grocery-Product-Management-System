package com.grocery.productmanagement.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.grocery.productmanagement.dto.ProductRequest;
import com.grocery.productmanagement.dto.ProductResponse;
import com.grocery.productmanagement.exception.InvalidProductException;
import com.grocery.productmanagement.exception.ResourceNotFoundException;
import com.grocery.productmanagement.model.Product;
import com.grocery.productmanagement.model.ProductCategories;
import com.grocery.productmanagement.repository.ProductRepository;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private static final int MAX_TOP_LIMIT = 100;

    private final ProductRepository productRepository;
    private final int lowStockThreshold;

    public ProductService(ProductRepository productRepository,
                          @Value("${app.low-stock-threshold:10}") int lowStockThreshold) {
        this.productRepository = productRepository;
        this.lowStockThreshold = lowStockThreshold;
    }

    // ------------------------------------------------------------------ CRUD

    /**
     * @param sort one of: id (default), name, category, price, quantity, lowStock.
     *             "lowStock" lists the lowest-stock items first.
     */
    public List<ProductResponse> getAllProducts(String sort) {
        return productRepository.findAll().stream()
                .sorted(comparatorFor(sort))
                .map(this::toResponse)
                .toList();
    }

    public ProductResponse getProductById(Long id) {
        return toResponse(findOrThrow(id));
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        validate(request);
        Product product = new Product();
        apply(product, request);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest request) {
        validate(request);
        Product product = findOrThrow(id);
        apply(product, request);
        return toResponse(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = findOrThrow(id);
        productRepository.delete(product);
    }

    /** The fixed list of categories shown in the dropdown menus. */
    public List<String> getCategories() {
        return ProductCategories.ALL;
    }

    // --------------------------------------------------------------- Reports

    /** Products priced at or above minPrice, cheapest first. */
    public List<ProductResponse> getProductsByMinPrice(BigDecimal minPrice) {
        if (minPrice == null || minPrice.signum() < 0) {
            throw new InvalidProductException("minPrice must be 0.00 or more");
        }
        return productRepository.findByPriceGreaterThanEqual(minPrice).stream()
                .sorted(Comparator.comparing(Product::getPrice).thenComparing(Product::getProductId))
                .map(this::toResponse)
                .toList();
    }

    /** Products in a category (case-insensitive), lowest stock first so restocking needs stand out. */
    public List<ProductResponse> getProductsByCategory(String category) {
        if (category == null || category.isBlank()) {
            throw new InvalidProductException("category must not be blank");
        }
        return productRepository.findByCategoryIgnoreCase(category.trim()).stream()
                .sorted(Comparator.comparing(Product::getQuantity).thenComparing(Product::getProductId))
                .map(this::toResponse)
                .toList();
    }

    /** The {@code limit} products with the highest stock. */
    public List<ProductResponse> getTopStockProducts(int limit) {
        if (limit < 1 || limit > MAX_TOP_LIMIT) {
            throw new InvalidProductException("limit must be between 1 and " + MAX_TOP_LIMIT);
        }
        return productRepository.findTopNByOrderByQuantityDesc(PageRequest.of(0, limit)).stream()
                .map(this::toResponse)
                .toList();
    }

    // --------------------------------------------------------------- Helpers

    /** Business rules: Price &gt; 0.00 and Quantity &gt;= 0 (plus required text fields). */
    void validate(ProductRequest request) {
        if (request == null) {
            throw new InvalidProductException("Product data is required");
        }
        if (request.getProductName() == null || request.getProductName().isBlank()) {
            throw new InvalidProductException("Product name is required");
        }
        if (request.getCategory() == null || request.getCategory().isBlank()) {
            throw new InvalidProductException("Category is required");
        }
        if (ProductCategories.canonical(request.getCategory()).isEmpty()) {
            throw new InvalidProductException(
                    "Category must be one of: " + String.join(", ", ProductCategories.ALL));
        }
        if (request.getPrice() == null || request.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidProductException("Price must be greater than 0.00");
        }
        if (request.getQuantity() == null || request.getQuantity() < 0) {
            throw new InvalidProductException("Quantity must be 0 or more");
        }
    }

    boolean isLowStock(int quantity) {
        return quantity < lowStockThreshold;
    }

    private Comparator<Product> comparatorFor(String sort) {
        String key = sort == null ? "id" : sort.trim().toLowerCase(Locale.ROOT);
        Comparator<Product> byId = Comparator.comparing(Product::getProductId);
        return switch (key) {
            case "name" -> Comparator.comparing((Product p) -> p.getProductName().toLowerCase(Locale.ROOT))
                    .thenComparing(byId);
            case "category" -> Comparator.comparing((Product p) -> p.getCategory().toLowerCase(Locale.ROOT))
                    .thenComparing(byId);
            case "price" -> Comparator.comparing(Product::getPrice).thenComparing(byId);
            case "quantity" -> Comparator.comparing(Product::getQuantity).reversed().thenComparing(byId);
            case "lowstock" -> Comparator.comparing(Product::getQuantity).thenComparing(byId);
            default -> byId;
        };
    }

    private Product findOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id " + id));
    }

    private void apply(Product product, ProductRequest request) {
        product.setProductName(request.getProductName().trim());
        product.setCategory(ProductCategories.canonical(request.getCategory())
                .orElseThrow(() -> new InvalidProductException("Category must be one of: "
                        + String.join(", ", ProductCategories.ALL))));
        product.setPrice(request.getPrice());
        product.setQuantity(request.getQuantity());
    }

    private ProductResponse toResponse(Product p) {
        return new ProductResponse(p.getProductId(), p.getProductName(), p.getCategory(),
                p.getPrice(), p.getQuantity(), isLowStock(p.getQuantity()));
    }
}
