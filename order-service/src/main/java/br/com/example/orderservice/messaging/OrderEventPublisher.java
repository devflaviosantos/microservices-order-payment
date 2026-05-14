package br.com.example.orderservice.messaging;

import br.com.example.orderservice.config.RabbitConfig;
import br.com.example.orderservice.domain.Order;
import br.com.example.orderservice.events.OrderCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishOrderCreated(Order order) {
        OrderCreatedEvent event = new OrderCreatedEvent(
                order.getId(),
                order.getCustomerId(),
                order.getAmount()
        );

        rabbitTemplate.convertAndSend(
                RabbitConfig.ORDER_EXCHANGE,
                RabbitConfig.ROUTING_ORDER_CREATED,
                event
        );

        log.info("Evento OrderCreated publicado para pedido: {}", order.getId());
    }
}
