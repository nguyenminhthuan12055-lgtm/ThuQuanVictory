package com.victory.thuquan.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "receipt_lines")
@Getter @Setter @NoArgsConstructor
public class ReceiptLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "receipt_id")
    private Receipt receipt;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "book_id")
    private Book book;
    private int qty;
    private long importPrice;
    public long getAmount() { return qty * importPrice; }
}
