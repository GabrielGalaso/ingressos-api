package io.github.gabrielgalaso.ingressos_api.entity;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

@Entity
@Table(name= "setores")
public class Setor {
    @ManyToOne
    @JoinColumn(name = "evento_id", nullable = false)
    private Local.Evento evento;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String nome;
    @Column(precision = 10, scale = 2, nullable = false)
    private BigDecimal preco;

}
