package com.victory.thuquan.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "invoices", uniqueConstraints = @UniqueConstraint(columnNames = {"series", "number"}))
@Getter @Setter @NoArgsConstructor
public class Invoice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 20)
    private String series;
    @Column(nullable = false)
    private int number;
    @Column(nullable = false)
    private LocalDate invoiceDate;
    private LocalDateTime createdAt = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    @Column(length = 150) private String buyerName;
    @Column(length = 200) private String buyerUnit;
    @Column(length = 30)  private String buyerTaxCode;
    @Column(length = 300) private String buyerAddress;
    @Column(length = 30)  private String buyerPhone;
    @Column(length = 30)  private String paymentMethod = "TM/CK";
    @Column(length = 50)  private String buyerAccount;
    /** Họ tên nhân viên bán hàng tại thời điểm lập hóa đơn (in ở mục "Người bán hàng"). */
    @Column(length = 100)
    private String sellerName;
    private long total;
    @Column(length = 50)
    private String createdBy;
    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<InvoiceLine> lines = new ArrayList<>();

    public String getNumberText() { return String.format("%d", number); }
}
