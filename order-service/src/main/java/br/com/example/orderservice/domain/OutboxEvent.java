// src/main/java/br/com/example/orderservice/domain/OutboxEvent.java
package br.com.example.orderservice.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "outbox_events")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "aggregate_id", nullable = false)
    private UUID aggregateId;       // id do pedido

    @Column(name = "event_type", nullable = false)
    private String eventType;       // ex: "OrderCreatedEvent"

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;         // evento serializado em JSON

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OutboxStatus status;    // PENDING, PUBLISHED

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @PrePersist
    private void prePersist() {
        this.createdAt = LocalDateTime.now();
        this.status = OutboxStatus.PENDING;
    }
}
