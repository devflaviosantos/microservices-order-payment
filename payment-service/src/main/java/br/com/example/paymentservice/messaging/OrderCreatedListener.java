// src/main/java/br/com/example/paymentservice/messaging/OrderCreatedListener.java
package br.com.example.paymentservice.messaging;

import br.com.example.paymentservice.config.RabbitConfig;
import br.com.example.paymentservice.events.OrderCreatedEvent;
import br.com.example.paymentservice.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCreatedListener {

    private final PaymentService paymentService;

    @RabbitListener(queues = RabbitConfig.PAYMENT_QUEUE)
    public void onOrderCreated(OrderCreatedEvent event) {
        log.info("Evento OrderCreated recebido para pedido: {}", event.orderId());
        paymentService.processPayment(event);
    }
}
