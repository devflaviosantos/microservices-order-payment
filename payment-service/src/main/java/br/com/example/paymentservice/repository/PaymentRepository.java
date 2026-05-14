// src/main/java/br/com/example/paymentservice/repository/PaymentRepository.java
package br.com.example.paymentservice.repository;

import br.com.example.paymentservice.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    boolean existsByOrderId(UUID orderId);
}
