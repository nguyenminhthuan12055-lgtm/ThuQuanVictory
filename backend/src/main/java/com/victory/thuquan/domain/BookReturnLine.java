package com.victory.thuquan.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "book_return_lines")
@Getter @Setter @NoArgsConstructor
public class BookReturnLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "return_id")
    private BookReturn bookReturn;
    @Column(name = "invoice_line_id", nullable = false)
    private Long invoiceLineId;
    @Column(name = "book_id", nullable = false)
    private Long bookId;
    @Column(length = 20) private String bookCode;
    @Column(length = 300) private String bookName;
    private int qty;
    private long unitPrice;
    private long amount;
}
