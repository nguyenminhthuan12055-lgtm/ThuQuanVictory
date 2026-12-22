package com.victory.thuquan.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;

/** Sổ kho: OPENING (tồn đầu), IMPORT (nhập, qty dương), SALE (bán, qty âm). */
@Entity @Table(name = "stock_movements", indexes = {
        @Index(name = "ix_mv_book", columnList = "book_id"),
        @Index(name = "ix_mv_date", columnList = "move_date")})
@Getter @Setter @NoArgsConstructor
public class StockMovement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "book_id", nullable = false)
    private Long bookId;
    @Column(name = "move_date", nullable = false)
    private LocalDate moveDate;
    @Column(name = "move_type", nullable = false, length = 10)
    private String moveType;
    @Column(nullable = false)
    private int qty;
    /** Giá bán tại thời điểm bán (chỉ dùng cho SALE) */
    private long salePrice;
    private Long invoiceId;
    private Long receiptId;

    public static StockMovement of(Long bookId, LocalDate date, String type, int qty, long salePrice) {
        StockMovement m = new StockMovement();
        m.bookId = bookId; m.moveDate = date; m.moveType = type; m.qty = qty; m.salePrice = salePrice;
        return m;
    }
}
