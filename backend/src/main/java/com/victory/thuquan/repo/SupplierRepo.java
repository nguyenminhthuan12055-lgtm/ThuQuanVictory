package com.victory.thuquan.repo;

import com.victory.thuquan.domain.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SupplierRepo extends JpaRepository<Supplier, Long> {
    Optional<Supplier> findByNameIgnoreCase(String name);
    List<Supplier> findAllByOrderByNameAsc();
}
