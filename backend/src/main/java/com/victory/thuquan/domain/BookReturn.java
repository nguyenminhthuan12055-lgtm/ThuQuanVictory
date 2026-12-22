package com.victory.thuquan.domain;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Phiếu trả sách: khách trả lại sách đã mua theo một hóa đơn. */
@Entity @Table(name = "book_returns")
@Getter @Setter @NoArgsConstructor
public class BookReturn {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(length = 30)
    private String code;
    @Column(nullable = false)
    private LocalDate returnDate;
    private LocalDateTime createdAt;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "invoice_id")
    private Invoice invoice;
    @Column(length = 500)
    private String reason;
    @Column(length = 50)
    private String createdBy;
    private long total;
    @OneToMany(mappedBy = "bookReturn", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<BookReturnLine> lines = new ArrayList<>();
}
