// src/main/java/br/com/example/paymentservice/config/RabbitConfig.java
package br.com.example.paymentservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class RabbitConfig {

    public static final String PAYMENT_EXCHANGE       = "payment.exchange";
    public static final String DLX_EXCHANGE           = "dlx.exchange";
    public static final String PAYMENT_QUEUE          = "payment.order-created";
    public static final String DLQ_PAYMENT            = "dlq.payment.order-created";
    public static final String ROUTING_PAYMENT_RESULT = "payment.result";

    @Bean
    public TopicExchange paymentExchange() {
        return ExchangeBuilder.topicExchange(PAYMENT_EXCHANGE).durable(true).build();
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return ExchangeBuilder.directExchange(DLX_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue paymentQueue() {
        return QueueBuilder.durable(PAYMENT_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", DLQ_PAYMENT)
                .build();
    }

    @Bean
    public Queue dlqPayment() {
        return QueueBuilder.durable(DLQ_PAYMENT).build();
    }

    @Bean
    public Binding dlqPaymentBinding(Queue dlqPayment, DirectExchange deadLetterExchange) {
        return BindingBuilder.bind(dlqPayment)
                .to(deadLetterExchange)
                .with(DLQ_PAYMENT);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        JsonMapper jsonMapper = JsonMapper.builder()
                .findAndAddModules()
                .build();
        return new JacksonJsonMessageConverter(jsonMapper);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory cf, MessageConverter converter) {
        RabbitTemplate template = new RabbitTemplate(cf);
        template.setMessageConverter(converter);
        return template;
    }
}
