package com.example.ecommerce.config; // Sesuaikan packagenya

import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
public class RabbitMQHealthIndicator implements HealthIndicator {
    private final ConnectionFactory connectionFactory;

    public RabbitMQHealthIndicator(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public Health health() {
        try {
            Connection connection = connectionFactory.createConnection();
            connection.close();
            return Health.up().withDetail("RabbitMQ", "Connected").build();
        } catch (Exception e) {
            return Health.down(e).withDetail("RabbitMQ", "Disconnected").build();
        }
    }
}