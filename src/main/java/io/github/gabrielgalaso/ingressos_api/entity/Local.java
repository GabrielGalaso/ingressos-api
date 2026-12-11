package io.github.gabrielgalaso.ingressos_api.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor


@Entity
@Table(name = "locais")
public class Local {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String nome;
    @Column(nullable = false)
    private String endereco;
    @Column(nullable = false)
    private String cidade;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor

    @Entity
    @Table(name= "eventos")
    public static class Evento {
        @ManyToOne
        @JoinColumn(name = "local_id", nullable = false)
        private Local local;

        @Id
        @GeneratedValue(strategy = GenerationType.IDENTITY)
        private Long id;
        @Column(nullable = false)
        private String nome;
        @Column(nullable = false)
        private String descricao;
        @Column(nullable = false)
        private LocalDateTime dataHora;
    }
}
