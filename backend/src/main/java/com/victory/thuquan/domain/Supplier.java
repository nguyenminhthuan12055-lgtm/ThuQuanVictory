package com.victory.thuquan.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "suppliers")
@Getter @Setter @NoArgsConstructor
public class Supplier {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 150)
    private String name;
    /** Tiền tố dùng để tự sinh mã sách, ví dụ FH -> FH0001 */
    @Column(nullable = false, length = 10)
    private String codePrefix = "S";
}
