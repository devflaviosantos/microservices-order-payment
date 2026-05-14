package br.com.example.orderservice.messaging;


import br.com.example.orderservice.domain.OrderStatus;
import br.com.example.orderservice.events.PaymentResultEvent;
import br.com.example.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentResultListener {

    private final OrderRepository orderRepository;

    @RabbitListener(queues = "order.payment-result")
    @Transactional
    public void onPaymentResult(PaymentResultEvent event) {
        log.info("Resultado de pagamento recebido para pedido: {}", event.orderId());

        orderRepository.findById(event.orderId()).ifPresent(order -> {
            if (order.getStatus() != OrderStatus.WAITING_PAYMENT) {
                log.warn("Pedido {} ignorado, status atual: {}", event.orderId(), order.getStatus());
                return;
            }

            if (event.approved()) {
                order.setStatus(OrderStatus.CONFIRMED);
                log.info("Pedido {} confirmado.", event.orderId());
            } else {
                order.setStatus(OrderStatus.CANCELLED);
                log.info("Pedido {} cancelado por falha no pagamento.", event.orderId());
            }

            orderRepository.save(order);
        });
    }
}
