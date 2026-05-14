package br.com.example.orderservice.domain;

public enum OrderStatus {
    PENDING,            // criado, aguardando envio ao pagamento
    WAITING_PAYMENT,    // evento publicado no RabbitMQ
    CONFIRMED,          // pagamento aprovado
    CANCELLED           // cancelado pelo cliente ou pagamento rejeitado
}
