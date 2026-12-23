package io.github.gabrielgalaso.ingressos_api.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter

@Entity
@Table(name = "ingressos")
public class Ingresso {
    @Id
   @GeneratedValue(strategy = GenerationType.IDENTITY)
   private Long id;

   @Column(nullable = false, unique = true)
   private String codigo;

   @ManyToOne
   @JoinColumn(name = "reserva_id", nullable = false)
   private Reserva reserva;

   @ManyToOne
   @JoinColumn(name = "assento_id", nullable = false)
   private Assento assento;

   @Column(nullable = false, precision = 10, scale = 2)
   private BigDecimal precoPago;

   @Enumerated(EnumType.STRING)
   @Column(nullable = false)
   private StatusIngresso status;

   @Column(nullable = false)
   private LocalDateTime emitidoEm;

   private LocalDateTime pdfGeradoEm; // fica nulo até a fila gerar o PDF
}

