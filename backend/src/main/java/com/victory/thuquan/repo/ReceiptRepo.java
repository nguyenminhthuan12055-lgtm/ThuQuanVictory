package com.victory.thuquan.repo;

import com.victory.thuquan.domain.Receipt;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReceiptRepo extends JpaRepository<Receipt, Long> {
    List<Receipt> findAllByOrderByIdDesc(Pageable pageable);
}
