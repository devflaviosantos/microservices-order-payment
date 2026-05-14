// src/main/java/br/com/example/orderservice/repository/OutboxEventRepository.java
package br.com.example.orderservice.repository;

import br.com.example.orderservice.domain.OutboxEvent;
import br.com.example.orderservice.domain.OutboxStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    List<OutboxEvent> findByStatus(OutboxStatus status);
}
