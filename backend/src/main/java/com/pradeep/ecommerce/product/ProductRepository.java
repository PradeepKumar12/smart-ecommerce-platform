package com.pradeep.ecommerce.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import javax.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, Long id);

    List<Product> findBySellerIdOrderByIdAsc(Long sellerId);

    List<Product> findByActiveTrueOrderByIdAsc();

    List<Product> findBySellerIdAndStockQuantityLessThanEqualOrderByStockQuantityAscIdAsc(
            Long sellerId, Integer threshold);

    Optional<Product> findByIdAndSellerId(Long id, Long sellerId);

    Page<Product> findByActiveTrue(Pageable pageable);

    Page<Product> findByStockQuantityLessThanEqual(Integer threshold, Pageable pageable);

    Optional<Product> findByIdAndActiveTrue(Long id);

    @Query("select p from Product p "
            + "where p.active = true "
            + "and (:name is null or lower(p.name) like lower(concat('%', :name, '%')) escape '!') "
            + "and (:minPrice is null or p.price >= :minPrice) "
            + "and (:maxPrice is null or p.price <= :maxPrice)")
    Page<Product> searchEscaped(@Param("name") String name,
                                @Param("minPrice") BigDecimal minPrice,
                                @Param("maxPrice") BigDecimal maxPrice,
                                Pageable pageable);

    default Page<Product> search(String name, BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        String literalName = name == null ? null : name.replace("!", "!!")
                .replace("%", "!%").replace("_", "!_");
        return searchEscaped(literalName, minPrice, maxPrice, pageable);
    }

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @Modifying(flushAutomatically = true)
    @Query("update Product p set p.stockQuantity = p.stockQuantity - :quantity, "
            + "p.updatedAt = CURRENT_TIMESTAMP "
            + "where p.id = :id and p.stockQuantity >= :quantity")
    int deductStockIfAvailable(@Param("id") Long id, @Param("quantity") int quantity);

    @Modifying(flushAutomatically = true)
    @Query("update Product p set p.stockQuantity = p.stockQuantity + :quantity, "
            + "p.updatedAt = CURRENT_TIMESTAMP "
            + "where p.id = :id and p.stockQuantity <= :maximumBeforeRestore")
    int restoreStockWithinCapacity(@Param("id") Long id, @Param("quantity") int quantity,
                                   @Param("maximumBeforeRestore") int maximumBeforeRestore);

    @Query("select p.name as name, p.stockQuantity as stockQuantity from Product p where p.id = :id")
    Optional<StockState> findStockState(@Param("id") Long id);

    interface StockState {
        String getName();
        Integer getStockQuantity();
    }
}
