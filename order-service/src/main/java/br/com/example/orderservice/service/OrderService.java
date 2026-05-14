package br.com.example.orderservice.service;

import br.com.example.orderservice.domain.Order;
import br.com.example.orderservice.domain.OrderStatus;
import br.com.example.orderservice.domain.OutboxEvent;
import br.com.example.orderservice.domain.OutboxStatus;
import br.com.example.orderservice.dto.CreateOrderRequest;
import br.com.example.orderservice.dto.OrderResponse;
import br.com.example.orderservice.events.OrderCreatedEvent;
import br.com.example.orderservice.repository.OrderRepository;
import br.com.example.orderservice.repository.OutboxEventRepository;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        log.info("Criando pedido para cliente: {}", request.customerId());

        Order order = Order.builder()
                .customerId(request.customerId())
                .amount(request.amount())
                .build();

        Order saved = orderRepository.save(order);
        saved.setStatus(OrderStatus.WAITING_PAYMENT);
        orderRepository.save(saved);

        // salva evento na outbox dentro da mesma transação
        saveOutboxEvent(saved);

        log.info("Pedido criado com id: {}", saved.getId());

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(UUID id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Pedido não encontrado: " + id));

        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findByCustomer(String customerId) {
        return orderRepository.findByCustomerId(customerId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void cancel(UUID id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Pedido não encontrado: " + id));

        if (order.getStatus() == OrderStatus.CONFIRMED) {
            throw new IllegalStateException("Pedido já confirmado não pode ser cancelado.");
        }

        order.setStatus(OrderStatus.CANCELLED);
        log.info("Pedido {} cancelado.", id);
    }

    private void saveOutboxEvent(Order order) {
        try {
            OrderCreatedEvent event = new OrderCreatedEvent(
                    order.getId(),
                    order.getCustomerId(),
                    order.getAmount()
            );

            String payload = objectMapper.writeValueAsString(event);

            OutboxEvent outboxEvent = OutboxEvent.builder()
                    .aggregateId(order.getId())
                    .eventType("OrderCreatedEvent")
                    .payload(payload)
                    .build();

            outboxEventRepository.save(outboxEvent);
            log.info("Evento salvo na outbox para pedido: {}", order.getId());

        } catch (Exception e) {
            throw new RuntimeException("Erro ao salvar evento na outbox", e);
        }
    }

    private OrderResponse toResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomerId(),
                order.getAmount(),
                order.getStatus(),
                order.getCreatedAt()
        );
    }
}
