package com.victory.thuquan.repo;

import com.victory.thuquan.domain.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockMovementRepo extends JpaRepository<StockMovement, Long> {
    boolean existsByBookId(Long bookId);
}
