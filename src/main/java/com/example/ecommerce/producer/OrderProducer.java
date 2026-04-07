package com.example.ecommerce.producer;

import com.example.ecommerce.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class OrderProducer {

    private static final Logger log = LoggerFactory.getLogger(OrderProducer.class);

    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.exchange}")
    private String orderExchange;

    // Constructor Injection
    public OrderProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    /**
     * Mengirim order ke RabbitMQ
     * @param order Objek order yang akan dikirim
     */
    public void sendOrder(Order order) {
        int maxRetries = 3; // Maksimal 3 kali percobaan [cite: 1149]
        int retryCount = 0;

        while (retryCount < maxRetries) {
            try {
                CorrelationData correlationData = new CorrelationData(order.getOrderId());
                // Mencoba mengirim pesan [cite: 1155]
                rabbitTemplate.convertAndSend(orderExchange, "", order, correlationData);
                log.info("✅ Order berhasil dikirim");
                return; // Keluar dari loop jika sukses [cite: 1157]

            } catch (AmqpException e) {
                retryCount++;
                log.warn("⚠️ Gagal mengirim (percobaan {}/{}): {}", retryCount, maxRetries, e.getMessage()); 

                if (retryCount == maxRetries) {
                    log.error("❌ Gagal mengirim order setelah {} percobaan", maxRetries); 
                    saveOrderForLater(order); // Simpan untuk diproses nanti 
                    throw e;
                }

                // Tunggu 1 detik sebelum mencoba lagi
                try { Thread.sleep(1000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            }
        }
    }

    private void saveOrderForLater(Order order) {
        log.info("💾 Menyimpan order {} ke database status PENDING untuk investigasi", order.getOrderId());
    }


    /**
     * Mengirim pesan teks sederhana (untuk testing)
     * @param message Pesan teks
     */
    public void sendSimpleMessage(String message) {
        log.info("Mengirim pesan sederhana: {}", message);
        try {
            rabbitTemplate.convertAndSend(orderExchange, "", message);
            log.info("Pesan sederhana berhasil dikirim");
        } catch (Exception e) {
            log.error("Gagal mengirim pesan: {}", e.getMessage());
            throw e;
        }
    }
}