package com.victory.thuquan.repo;

import com.victory.thuquan.domain.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface InvoiceRepo extends JpaRepository<Invoice, Long> {
    @Query("select i from Invoice i where i.invoiceDate >= :fromDate and i.invoiceDate <= :toDate order by i.id desc")
    List<Invoice> between(@Param("fromDate") LocalDate from, @Param("toDate") LocalDate to);
}
