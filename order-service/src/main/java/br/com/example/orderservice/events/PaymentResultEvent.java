package br.com.example.orderservice.events;

import java.util.UUID;

public record PaymentResultEvent(
    UUID orderId,
    boolean approved
) {}
