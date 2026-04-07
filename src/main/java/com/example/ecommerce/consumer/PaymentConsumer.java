package com.example.ecommerce.consumer;

import com.example.ecommerce.model.Order;
import com.rabbitmq.client.Channel; // Tambahkan import ini
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders; // Tambahkan import ini
import org.springframework.messaging.handler.annotation.Header; // Tambahkan import ini
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
public class PaymentConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentConsumer.class);

    /**
     * Listener untuk payment queue dengan Manual Acknowledgment
     */
    @RabbitListener(
        queues = "${rabbitmq.queue.payment}", 
        concurrency = "3-5" // Tetap menggunakan concurrency sesuai kode awalmu [cite: 1518]
    )
    public void receiveOrder(Order order, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {

        log.info("===========================================");
        log.info("Order ID: {}", order.getOrderId());
        log.info("Customer: {}", order.getCustomerName());
        log.info("Total: Rp {}", order.getPrice().multiply(new BigDecimal(order.getQuantity())));
        log.info("===========================================");

        try {
            // 1. Validasi order
            validateOrder(order);

            // 2. Proses pembayaran
            processPayment(order);

            // 3. MANUAL ACKNOWLEDGE: Beritahu RabbitMQ bahwa pesan sukses diproses [cite: 1551, 1552]
            // Parameter 'false' artinya hanya meng-ack pesan ini saja
            channel.basicAck(deliveryTag, false); 
            log.info("✅ Pesan di-ACK (Selesai): {}", order.getOrderId());

        } catch (IllegalArgumentException e) {
            // Error validasi: Jangan diproses lagi, buang pesan atau masukkan ke DLQ [cite: 1559, 1572]
            log.error("❌ Validasi gagal: {}", e.getMessage());
            try {
                // basicNack dengan requeue = false agar masuk ke Dead Letter Queue 
                channel.basicNack(deliveryTag, false, false);
            } catch (Exception ex) {
                log.error("Gagal mengirim Nack untuk error validasi");
            }

        } catch (Exception e) {
            // Error teknis/lainnya: Coba kirim balik ke antrian (requeue) agar diproses lagi nanti [cite: 1558, 1574]
            log.error("❌ Error saat proses payment: {}", e.getMessage());
            try {
                // basicNack dengan requeue = true 
                channel.basicNack(deliveryTag, false, true);
                log.info("🔄 Pesan dikirim balik ke antrian (Requeued)");
            } catch (Exception ex) {
                log.error("Gagal mengirim Nack untuk retry");
            }
        }
    }

    private void validateOrder(Order order) {
        log.info("Memvalidasi order...");
        if (order.getOrderId() == null || order.getOrderId().isEmpty()) throw new IllegalArgumentException("Order ID kosong");
        if (order.getQuantity() <= 0) throw new IllegalArgumentException("Quantity <= 0");
        log.info("✅ Validasi berhasil");
    }

    private void processPayment(Order order) {
        log.info("Memproses pembayaran...");
        simulateDelay(2000, "Proses transaksi"); // Simulasi proses 2 detik [cite: 1587]
        log.info("✅ Pembayaran selesai");
    }

    private void simulateDelay(long millis, String processName) {
        try {
            log.info("⏳ {} ({} ms)...", processName, millis);
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

// Backup
// package com.example.ecommerce.consumer;

// import com.example.ecommerce.model.Order;
// import org.slf4j.Logger;
// import org.slf4j.LoggerFactory;
// import org.springframework.amqp.rabbit.annotation.RabbitListener;
// import org.springframework.amqp.AmqpRejectAndDontRequeueException;
// import org.springframework.stereotype.Service;

// import java.math.BigDecimal;

// @Service
// public class PaymentConsumer {

//     private static final Logger log = LoggerFactory.getLogger(PaymentConsumer.class);

//     /**
//      * Listener untuk payment queue
//      * Method ini akan dipanggil otomatis saat ada pesan masuk
//      */
//     @RabbitListener(queues = "${rabbitmq.queue.payment}", concurrency = "3-5" // Minimal 3, maksimal 5 consumer threads
//     )
//     public void receiveOrder(Order order) {

//         log.info("===========================================");
//         log.info("Order ID: {}", order.getOrderId());
//         log.info("Customer: {}", order.getCustomerName());
//         log.info("Produk: {}", order.getProductName());
//         log.info("Quantity: {}", order.getQuantity());
//         log.info("Price: Rp {}", order.getPrice());
//         log.info("Total: Rp {}", order.getPrice().multiply(
//                 new BigDecimal(order.getQuantity())));
//         log.info("Order Date: {}", order.getOrderDate());
//         log.info("===========================================");

//         try {
//             // Validasi order
//             validateOrder(order);

//             // Proses pembayaran
//             processPayment(order);

//             log.info("✅ Pembayaran berhasil untuk order: {}", order.getOrderId());

//         } catch (IllegalArgumentException e) {
//             // Error validasi - jangan retry
//             log.error("❌ Validasi gagal: {}", e.getMessage());
//             throw new AmqpRejectAndDontRequeueException(e);

//         } catch (Exception e) {
//             // Error lain - bisa retry
//             log.error("❌ Error saat proses payment: {}", e.getMessage());
//             log.error("Stack trace:", e);
//             throw e; // Akan trigger retry jika dikonfigurasi
//         }
//     }

//     /**
//      * Validasi order sebelum diproses
//      */
//     private void validateOrder(Order order) {
//         log.info("Memvalidasi order...");

//         if (order.getOrderId() == null || order.getOrderId().isEmpty()) {
//             throw new IllegalArgumentException("Order ID tidak boleh kosong");
//         }

//         if (order.getCustomerName() == null || order.getCustomerName().isEmpty()) {
//             throw new IllegalArgumentException("Customer name tidak boleh kosong");
//         }

//         if (order.getQuantity() <= 0) {
//             throw new IllegalArgumentException("Quantity harus lebih dari 0");
//         }

//         if (order.getPrice() == null || order.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
//             throw new IllegalArgumentException("Price harus lebih dari 0");
//         }

//         log.info("✅ Validasi berhasil");
//     }

//     /**
//      * Simulasi proses pembayaran
//      */
//     private void processPayment(Order order) {
//         log.info("Memproses pembayaran...");

//         // Step 1: Verifikasi data customer
//         log.info("Step 1: Verifikasi data customer");
//         simulateDelay(1000, "Verifikasi customer");

//         // Step 2: Cek ketersediaan payment method
//         log.info("Step 2: Cek payment method");
//         simulateDelay(500, "Cek payment method");

//         // Step 3: Proses transaksi
//         log.info("Step 3: Proses transaksi");
//         BigDecimal total = order.getPrice().multiply(new BigDecimal(order.getQuantity()));
//         log.info("Total transaksi: Rp {}", total);
//         simulateDelay(1000, "Proses transaksi");

//         // Step 4: Generate payment receipt
//         log.info("Step 4: Generate receipt");
//         String receiptNumber = "PAY-" + order.getOrderId().substring(0, 8).toUpperCase();
//         log.info("Receipt Number: {}", receiptNumber);
//         simulateDelay(500, "Generate receipt");

//         log.info("✅ Pembayaran selesai - Receipt: {}", receiptNumber);
//     }

//     /**
//      * Simulasi delay untuk proses yang memakan waktu
//      */
//     private void simulateDelay(long millis, String processName) {
//         try {
//             log.info("⏳ {} ({} ms)...", processName, millis);
//             Thread.sleep(millis);
//         } catch (InterruptedException e) {
//             Thread.currentThread().interrupt();
//             log.error("Process interrupted: {}", processName);
//         }
//     }
// }