package com.victory.thuquan.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "settings")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Setting {
    @Id @Column(length = 100)
    private String id;
    @Column(length = 500)
    private String val;
}
