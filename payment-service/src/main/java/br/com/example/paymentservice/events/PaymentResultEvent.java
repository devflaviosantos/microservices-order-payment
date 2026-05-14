package br.com.example.paymentservice.events;

import java.util.UUID;

public record PaymentResultEvent(
        UUID orderId,
        boolean approved
) {}
