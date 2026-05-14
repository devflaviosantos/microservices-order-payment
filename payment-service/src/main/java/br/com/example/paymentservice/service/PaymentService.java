package br.com.example.paymentservice.service;

import br.com.example.paymentservice.domain.Payment;
import br.com.example.paymentservice.domain.PaymentStatus;
import br.com.example.paymentservice.events.OrderCreatedEvent;
import br.com.example.paymentservice.events.PaymentResultEvent;
import br.com.example.paymentservice.messaging.PaymentEventPublisher;
import br.com.example.paymentservice.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentEventPublisher paymentEventPublisher;

    @Transactional
    public void processPayment(OrderCreatedEvent event) {

        // IDEMPOTÊNCIA — ignora se já foi processado
        if (paymentRepository.existsByOrderId(event.orderId())) {
            log.warn("Pagamento para pedido {} já foi processado. Ignorando.", event.orderId());
            return;
        }

        log.info("Processando pagamento para pedido: {}", event.orderId());

        // Regra simples: valores abaixo de 1000 são aprovados
        boolean approved = event.amount()
                .compareTo(new java.math.BigDecimal("1000")) < 0;

        Payment payment = Payment.builder()
                .orderId(event.orderId())
                .customerId(event.customerId())
                .amount(event.amount())
                .status(approved ? PaymentStatus.APPROVED : PaymentStatus.REJECTED)
                .build();

        paymentRepository.save(payment);

        log.info("Pagamento {} para pedido: {}",
                approved ? "aprovado" : "rejeitado",
                event.orderId());

        PaymentResultEvent result = new PaymentResultEvent(event.orderId(), approved);
        paymentEventPublisher.publishPaymentResult(result);
    }
}
