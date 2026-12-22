package com.victory.thuquan.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "receipts")
@Getter @Setter @NoArgsConstructor
public class Receipt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(length = 30)
    private String code;
    @Column(nullable = false)
    private LocalDate receiptDate;
    @ManyToOne(fetch = FetchType.EAGER) @JoinColumn(name = "supplier_id")
    private Supplier supplier;
    @Column(length = 500)
    private String note;
    @Column(length = 50)
    private String createdBy;
    private LocalDateTime createdAt = LocalDateTime.now();
    private long total;
    @OneToMany(mappedBy = "receipt", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ReceiptLine> lines = new ArrayList<>();
}
