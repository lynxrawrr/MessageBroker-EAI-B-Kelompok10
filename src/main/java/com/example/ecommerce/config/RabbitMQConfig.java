package com.example.ecommerce.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class RabbitMQConfig {

    private static final Logger log = LoggerFactory.getLogger(RabbitMQConfig.class);

    // Queue per service
    @Value("${rabbitmq.queue.payment}")
    private String paymentQueue;

    @Value("${rabbitmq.queue.inventory}")
    private String inventoryQueue;

    @Value("${rabbitmq.queue.email}")
    private String emailQueue;

    // Fanout Exchange
    @Value("${rabbitmq.exchange}")
    private String fanoutExchange;

    // Dead Letter Queue
    @Value("${rabbitmq.dlq}")
    private String deadLetterQueue;

    @Value("${rabbitmq.dlx}")
    private String deadLetterExchange;

    @Value("${rabbitmq.dlq.routingkey}")
    private String deadLetterRoutingKey;

    // === QUEUES ===
    // Setiap queue dikonfigurasi dengan DLQ fallback:
    // jika pesan gagal diproses setelah semua retry, dikirim ke DLQ
    @Bean
    public Queue paymentQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", deadLetterExchange);
        args.put("x-dead-letter-routing-key", deadLetterRoutingKey);

        return new Queue(paymentQueue, true, false, false, args);
    }

    @Bean
    public Queue inventoryQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", deadLetterExchange);
        args.put("x-dead-letter-routing-key", deadLetterRoutingKey);

        return new Queue(inventoryQueue, true, false, false, args);
    }

    @Bean
    public Queue emailQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", deadLetterExchange);
        args.put("x-dead-letter-routing-key", deadLetterRoutingKey);

        return new Queue(emailQueue, true, false, false, args);
    }

    // === FANOUT EXCHANGE ===
    // FanoutExchange: setiap pesan dikirim ke SEMUA queue yang terhubung
    // (berbeda dengan DirectExchange yang membutuhkan routing key)
    @Bean
    public FanoutExchange orderFanoutExchange() {
        return new FanoutExchange(fanoutExchange);
    }

    // === BINDINGS ===
    // Menghubungkan setiap queue ke Fanout Exchange
    // Fanout tidak memerlukan routing key
    @Bean
    public Binding paymentBinding() {
        return BindingBuilder.bind(paymentQueue()).to(orderFanoutExchange());
    }

    @Bean
    public Binding inventoryBinding() {
        return BindingBuilder.bind(inventoryQueue()).to(orderFanoutExchange());
    }

    @Bean
    public Binding emailBinding() {
        return BindingBuilder.bind(emailQueue()).to(orderFanoutExchange());
    }

    // === DEAD LETTER QUEUE ===
    @Bean
    public DirectExchange deadLetterExchange() {
        return new DirectExchange(deadLetterExchange);
    }

    @Bean
    public Queue deadLetterQueue() {
        return new Queue(deadLetterQueue, true);
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue())
                .to(deadLetterExchange())
                .with(deadLetterRoutingKey);
    }

    // === MESSAGE CONVERTER ===
    // PENTING: Harus menggunakan ObjectMapper dengan JavaTimeModule
    // agar field LocalDateTime pada Order bisa dikonversi ke/dari JSON.
    // Tanpa ini, aplikasi akan crash dengan MessageConversionException.
    @Bean
    public MessageConverter jsonMessageConverter() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        return new Jackson2JsonMessageConverter(objectMapper);
    }

    // === RABBIT TEMPLATE ===
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(jsonMessageConverter());

        // Publisher confirm callback
        rabbitTemplate.setConfirmCallback((correlationData, ack, cause) -> {
            if (ack) {
                // Jika RabbitMQ menjawab 'true' (Acknowledge) [cite: 1194]
                log.info("🔔 Konfirmasi Broker: Pesan {} BERHASIL sampai ke RabbitMQ",
                        correlationData != null ? correlationData.getId() : "unknown");
            } else {
                // Jika RabbitMQ menjawab 'false' (Nack) [cite: 1197]
                log.error("🚨 Konfirmasi Broker: Pesan GAGAL diterima RabbitMQ. Alasan: {}", cause);
            }
        });

        return rabbitTemplate;
    }
}