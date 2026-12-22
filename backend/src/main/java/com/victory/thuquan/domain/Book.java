package com.victory.thuquan.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "books")
@Getter @Setter @NoArgsConstructor
public class Book {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 20)
    private String code;
    @Column(nullable = false, length = 300)
    private String name;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "category_id")
    private Category category;
    @ManyToOne(fetch = FetchType.EAGER, optional = false) @JoinColumn(name = "supplier_id")
    private Supplier supplier;
    @Column(nullable = false, length = 20)
    private String unit = "Quyển";
    private long importPrice;
    private long salePrice;
    private int stock;
    private int minStock = 10;
    private boolean active = true;
}
