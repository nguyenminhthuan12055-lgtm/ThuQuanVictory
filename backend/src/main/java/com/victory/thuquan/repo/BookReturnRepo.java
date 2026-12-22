package com.victory.thuquan.repo;

import com.victory.thuquan.domain.BookReturn;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BookReturnRepo extends JpaRepository<BookReturn, Long> {
    List<BookReturn> findAllByOrderByIdDesc(Pageable pageable);
}
