package com.victory.thuquan.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "invoice_lines")
@Getter @Setter @NoArgsConstructor
public class InvoiceLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "invoice_id")
    private Invoice invoice;
    @Column(name = "book_id", nullable = false)
    private Long bookId;
    @Column(length = 20) private String bookCode;
    @Column(length = 300) private String bookName;
    @Column(length = 20) private String unit;
    private int qty;
    /** Số lượng khách đã trả lại (tối đa bằng qty). */
    private int returnedQty;
    private long unitPrice;
    private long amount;
}
