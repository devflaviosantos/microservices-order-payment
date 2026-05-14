# Microservices Order & Payment System

Sistema de pedidos e pagamentos construído com arquitetura de microserviços, utilizando Spring Boot, RabbitMQ e PostgreSQL.

## Arquitetura

```
cliente
  └── api-gateway:8080
        ├── order-service:8081
        │     └── PostgreSQL (orders)
        └── payment-service:8082
              └── PostgreSQL (payments)

order-service ──► RabbitMQ ──► payment-service
payment-service ──► RabbitMQ ──► order-service
```

## Serviços

| Serviço | Porta | Descrição |
|---------|-------|-----------|
| `api-gateway` | 8080 | Ponto de entrada único, roteamento |
| `order-service` | 8081 | Gestão de pedidos |
| `payment-service` | 8082 | Processamento de pagamentos |

## Tecnologias

- **Java 21**
- **Spring Boot 4.0.6**
- **Spring Cloud Gateway** — roteamento e ponto de entrada único
- **Spring Data JPA + Hibernate** — persistência
- **Spring AMQP + RabbitMQ** — mensageria assíncrona
- **PostgreSQL** — banco de dados (um por serviço)
- **Lombok** — redução de boilerplate
- **Docker + Docker Compose** — infraestrutura local

## Padrões implementados

- **Database per Service** — cada serviço tem seu próprio banco de dados isolado
- **Outbox Pattern** — garante que eventos só são publicados após commit da transação
- **Idempotência** — pagamentos não são processados duas vezes para o mesmo pedido
- **Dead Letter Queue (DLQ)** — mensagens com falha são redirecionadas para filas de erro

## Fluxo completo

```
1. Cliente faz POST /orders no gateway (porta 8080)
2. Gateway roteia para order-service (porta 8081)
3. Order-service salva pedido com status WAITING_PAYMENT
4. Order-service salva OrderCreatedEvent na tabela outbox (mesma transação)
5. Scheduler lê a outbox a cada 5s e publica no RabbitMQ
6. Payment-service consome OrderCreatedEvent da fila payment.order-created
7. Payment-service verifica idempotência (existsByOrderId)
8. Payment-service processa o pagamento e salva resultado
9. Payment-service publica PaymentResultEvent no RabbitMQ
10. Order-service consome PaymentResultEvent e atualiza status do pedido
11. Pedido fica CONFIRMED ou CANCELLED
```

## Estrutura do projeto

```
microservices-order-payment/
├── api-gateway/
│   └── src/main/
│       ├── java/br/com/example/apigateway/
│       │   └── ApiGatewayApplication.java
│       └── resources/
│           └── application.yml
│
├── order-service/
│   └── src/main/
│       ├── java/br/com/example/orderservice/
│       │   ├── config/
│       │   │   └── RabbitConfig.java
│       │   ├── controller/
│       │   │   └── OrderController.java
│       │   ├── domain/
│       │   │   ├── Order.java
│       │   │   ├── OrderStatus.java
│       │   │   ├── OutboxEvent.java
│       │   │   └── OutboxStatus.java
│       │   ├── dto/
│       │   │   ├── CreateOrderRequest.java
│       │   │   └── OrderResponse.java
│       │   ├── events/
│       │   │   ├── OrderCreatedEvent.java
│       │   │   └── PaymentResultEvent.java
│       │   ├── messaging/
│       │   │   ├── OrderEventPublisher.java
│       │   │   ├── OutboxScheduler.java
│       │   │   └── PaymentResultListener.java
│       │   ├── repository/
│       │   │   ├── OrderRepository.java
│       │   │   └── OutboxEventRepository.java
│       │   └── service/
│       │       └── OrderService.java
│       └── resources/
│           └── application.yml
│
└── payment-service/
    └── src/main/
        ├── java/br/com/example/paymentservice/
        │   ├── config/
        │   │   └── RabbitConfig.java
        │   ├── domain/
        │   │   ├── Payment.java
        │   │   └── PaymentStatus.java
        │   ├── events/
        │   │   ├── OrderCreatedEvent.java
        │   │   └── PaymentResultEvent.java
        │   ├── messaging/
        │   │   ├── OrderCreatedListener.java
        │   │   └── PaymentEventPublisher.java
        │   ├── repository/
        │   │   └── PaymentRepository.java
        │   └── service/
        │       └── PaymentService.java
        └── resources/
            └── application.yml
```

## Pré-requisitos

- Java 21+
- Maven 3.9+
- Docker e Docker Compose

## Como rodar

### 1. Clone o repositório

```bash
git clone https://github.com/seu-usuario/microservices-order-payment.git
cd microservices-order-payment
```

### 2. Suba a infraestrutura

```bash
docker-compose up -d
```

Isso sobe:
- PostgreSQL na porta `5432` (banco `orders`)
- PostgreSQL na porta `5433` (banco `payments`)
- RabbitMQ na porta `5672` (painel em `15672`)

### 3. Rode os serviços

Em terminais separados:

```bash
# Terminal 1
cd order-service
mvn spring-boot:run

# Terminal 2
cd payment-service
mvn spring-boot:run

# Terminal 3
cd api-gateway
mvn spring-boot:run
```

### 4. Acesse os serviços

| Serviço | URL |
|---------|-----|
| API Gateway | http://localhost:8080 |
| RabbitMQ Painel | http://localhost:15672 (guest/guest) |

## Endpoints

### Pedidos — via gateway (porta 8080)

#### Criar pedido
```bash
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d '{
    "customerId": "cliente-123",
    "amount": 150.00
  }'
```

Resposta:
```json
{
  "id": "uuid-do-pedido",
  "customerId": "cliente-123",
  "amount": 150.00,
  "status": "WAITING_PAYMENT",
  "createdAt": "2026-05-13T21:26:51"
}
```

#### Consultar pedido
```bash
curl http://localhost:8080/orders/{id}
```

#### Listar pedidos do cliente
```bash
curl http://localhost:8080/orders?customerId=cliente-123
```

#### Cancelar pedido
```bash
curl -X DELETE http://localhost:8080/orders/{id}
```

## Status do pedido

| Status | Descrição |
|--------|-----------|
| `WAITING_PAYMENT` | Pedido criado, aguardando processamento do pagamento |
| `CONFIRMED` | Pagamento aprovado |
| `CANCELLED` | Pagamento rejeitado ou pedido cancelado |

## Regra de aprovação de pagamento

Pedidos com `amount` menor que `1000.00` são **aprovados**.  
Pedidos com `amount` maior ou igual a `1000.00` são **rejeitados**.

## Filas RabbitMQ

| Fila | Descrição |
|------|-----------|
| `payment.order-created` | Eventos de pedidos criados, consumidos pelo payment-service |
| `order.payment-result` | Resultados de pagamentos, consumidos pelo order-service |
| `dlq.payment.order-created` | Dead letter queue para falhas no processamento |

## Docker Compose

```yaml
services:
  order-db:
    image: postgres:15
    environment:
      POSTGRES_DB: orders
      POSTGRES_PASSWORD: secret
    ports:
      - "5432:5432"

  payment-db:
    image: postgres:15
    environment:
      POSTGRES_DB: payments
      POSTGRES_PASSWORD: secret
    ports:
      - "5433:5432"

  rabbitmq:
    image: rabbitmq:3-management
    ports:
      - "5672:5672"
      - "15672:15672"
```

## Próximos passos

- [ ] Flyway — migrations versionadas
- [ ] Autenticação JWT no gateway
- [ ] Testes unitários com Mockito
- [ ] Testes de integração com Testcontainers
- [ ] Tracing distribuído com Zipkin
- [ ] Containerizar os serviços com Dockerfile

## Autor

Desenvolvido para estudo de arquitetura de microserviços com Java e Spring Boot.
