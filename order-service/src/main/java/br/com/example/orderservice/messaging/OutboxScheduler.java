package br.com.example.orderservice.messaging;

import br.com.example.orderservice.config.RabbitConfig;
import br.com.example.orderservice.domain.OutboxEvent;
import br.com.example.orderservice.domain.OutboxStatus;
import br.com.example.orderservice.events.OrderCreatedEvent;
import br.com.example.orderservice.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxScheduler {

    private final OutboxEventRepository outboxEventRepository;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelay = 5000)
    @Transactional
    public void processOutboxEvents() {
        List<OutboxEvent> pendingEvents = outboxEventRepository
                .findByStatus(OutboxStatus.PENDING);

        if (pendingEvents.isEmpty()) {
            return;
        }

        log.info("Processando {} eventos pendentes na outbox.", pendingEvents.size());

        for (OutboxEvent event : pendingEvents) {
            try {
                // deserializa o payload de volta para o objeto
                OrderCreatedEvent orderCreatedEvent = objectMapper.readValue(
                        event.getPayload(),
                        OrderCreatedEvent.class
                );

                rabbitTemplate.convertAndSend(
                        RabbitConfig.ORDER_EXCHANGE,
                        RabbitConfig.ROUTING_ORDER_CREATED,
                        orderCreatedEvent  // publica o objeto, não a String
                );

                event.setStatus(OutboxStatus.PUBLISHED);
                event.setPublishedAt(LocalDateTime.now());
                outboxEventRepository.save(event);

                log.info("Evento {} publicado e marcado como PUBLISHED.", event.getId());

            } catch (Exception e) {
                log.error("Erro ao publicar evento {}: {}", event.getId(), e.getMessage());
            }
        }
    }
}
