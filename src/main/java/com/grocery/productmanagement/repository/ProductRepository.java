package com.grocery.productmanagement.repository;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.grocery.productmanagement.model.Product;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /** Products whose price is greater than or equal to the given minimum. */
    List<Product> findByPriceGreaterThanEqual(BigDecimal minPrice);

    /** Products in a category (case-insensitive match). */
    List<Product> findByCategoryIgnoreCase(String category);

    /**
     * Highest-stock products first; the page size of the {@link Pageable}
     * acts as the "top N" limit.
     * <p>
     * An explicit @Query is used on purpose: Spring Data would otherwise read the
     * "Top" in the method name as "Top 1" and cap the result at a single row.
     */
    @Query("SELECT p FROM Product p ORDER BY p.quantity DESC, p.productId ASC")
    List<Product> findTopNByOrderByQuantityDesc(Pageable pageable);
}
