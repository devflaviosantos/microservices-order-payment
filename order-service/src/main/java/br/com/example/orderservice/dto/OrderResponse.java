package br.com.example.orderservice.dto;

import br.com.example.orderservice.domain.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        String customerId,
        BigDecimal amount,
        OrderStatus status,
        LocalDateTime createdAt
) {
}
