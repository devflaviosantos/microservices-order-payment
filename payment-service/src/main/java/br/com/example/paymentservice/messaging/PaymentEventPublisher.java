package br.com.example.paymentservice.messaging;

import br.com.example.paymentservice.config.RabbitConfig;
import br.com.example.paymentservice.events.PaymentResultEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishPaymentResult(PaymentResultEvent event) {
        rabbitTemplate.convertAndSend(
                RabbitConfig.PAYMENT_EXCHANGE,
                RabbitConfig.ROUTING_PAYMENT_RESULT,
                event
        );

        log.info("Evento PaymentResult publicado para pedido: {}", event.orderId());
    }
}
