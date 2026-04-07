package com.example.ecommerce.consumer;

import com.example.ecommerce.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class EmailConsumer {
    private static final Logger log = LoggerFactory.getLogger(EmailConsumer.class);

    @RabbitListener(queues = "${rabbitmq.queue.email}")
    public void receiveOrder(Order order) {
        log.info("📧 EMAIL SERVICE - Menerima Order: {}", order.getOrderId());
        try {
            sendOrderConfirmationEmail(order);
            log.info("✅ Email konfirmasi terkirim ke {}", order.getCustomerName());
        } catch (Exception e) {
            log.error("❌ Gagal kirim email: {}", e.getMessage());
            // Email failure tidak critical, log saja
        }
    }

    private void sendOrderConfirmationEmail(Order order) {
        log.info("Mengirim email ke customer...");
        try {
            Thread.sleep(1000); // Simulasi proses kirim email
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        log.info("===========================================");
        log.info("📧 EMAIL CONTENT");
        log.info("===========================================");
        log.info("To: customer@example.com");
        log.info("Subject: Order Confirmation - {}", order.getOrderId());
        log.info("");
        log.info("Dear {},", order.getCustomerName());
        log.info("Thank you for your order!");
        log.info(" Product: {}", order.getProductName());
        log.info(" Quantity: {}", order.getQuantity());
        log.info(" Total: Rp {}", order.getPrice().multiply(new java.math.BigDecimal(order.getQuantity())));
        log.info("===========================================");
    }
}