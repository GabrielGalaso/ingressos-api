package io.github.gabrielgalaso.ingressos_api.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

@Entity

@Table(name= "assentos", uniqueConstraints = {
        @UniqueConstraint(
                name = "assentos_setor_fila_numero",
                columnNames = {"setor_id", "fila", "numero"})})
public class Assento {
    @ManyToOne
    @JoinColumn(name = "setor_id", nullable = false)
    private Setor setor;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String fila;
    @Column(nullable = false)
    private int numero;
    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private StatusAssento status;

    @Version
    private Long versao;
}
