package com.victory.thuquan.repo;

import com.victory.thuquan.domain.Book;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface BookRepo extends JpaRepository<Book, Long> {

    @Query("select b from Book b join fetch b.category join fetch b.supplier where b.active = true "
            + "and (:cat is null or b.category.id = :cat) "
            + "and (:sup is null or b.supplier.id = :sup) "
            + "and (lower(b.name) like lower(concat('%', :q, '%')) or lower(b.code) like lower(concat('%', :q, '%'))) "
            + "order by b.code")
    List<Book> filter(@Param("q") String q, @Param("cat") Long cat, @Param("sup") Long sup);

    @Query("select b from Book b join fetch b.category join fetch b.supplier where b.active = true "
            + "and (lower(b.name) like lower(concat('%', :q, '%')) or lower(b.code) like lower(concat('%', :q, '%'))) "
            + "order by b.code")
    List<Book> search(@Param("q") String q, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Book b where b.id = :id")
    Optional<Book> lockById(@Param("id") Long id);

    Optional<Book> findTopByCodeStartingWithOrderByCodeDesc(String prefix);

    @Query("select b from Book b join fetch b.category join fetch b.supplier where b.active = true and b.stock <= b.minStock order by b.stock, b.code")
    List<Book> lowStock(Pageable pageable);

    @Query("select count(b) from Book b where b.active = true and b.stock <= b.minStock")
    long countLowStock();

    long countByActiveTrue();
    boolean existsByCategoryId(Long categoryId);
    boolean existsBySupplierId(Long supplierId);
}
