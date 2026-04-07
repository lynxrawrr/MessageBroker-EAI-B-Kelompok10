package com.example.ecommerce.consumer;

import com.example.ecommerce.model.Order;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class InventoryConsumer {

    private static final Logger log = LoggerFactory.getLogger(InventoryConsumer.class);

    // Simulasi database stok
    // Dalam aplikasi nyata, ini dari database
    private static final java.util.Map<String, Integer> inventory = new java.util.HashMap<>();

    static {
        // Initial stock
        inventory.put("Laptop ASUS", 50);
        inventory.put("Smartphone Samsung", 100);
        inventory.put("Headphone Sony", 75);
        inventory.put("Tablet iPad", 30);
    }

    /**
     * Listener untuk inventory queue
     */
    @RabbitListener(queues = "${rabbitmq.queue.inventory}")
    public void receiveOrder(Order order) {

        log.info("===========================================");
        log.info("Order ID: {}", order.getOrderId());
        log.info("Produk: {}", order.getProductName());
        log.info("Quantity: {}", order.getQuantity());
        log.info("===========================================");

        try {
            // Cek stok
            checkStock(order);

            // Update stok
            updateStock(order);

            log.info("✅ Inventory berhasil diupdate untuk order: {}", order.getOrderId());

        } catch (IllegalStateException e) {
            // Stok tidak cukup
            log.error("❌ Stok tidak cukup: {}", e.getMessage());
            handleInsufficientStock(order);

        } catch (Exception e) {
            log.error("❌ Error saat update inventory: {}", e.getMessage());
            throw e;
        }
    }

    /**
     * Cek ketersediaan stok
     */
    private void checkStock(Order order) {
        String productName = order.getProductName();
        int requestedQty = order.getQuantity();
        Integer currentStock = inventory.get(productName);

        if (currentStock == null) {
            log.warn("Produk {} tidak ditemukan dalam inventory", productName);
            // Anggap stok 0
            currentStock = 0;
        }

        log.info("Stok saat ini: {} unit", currentStock);
        log.info("Quantity diminta: {} unit", requestedQty);

        if (currentStock < requestedQty) {
            throw new IllegalStateException(
                    String.format(
                            "Stok %s tidak cukup. Diminta: %d, Tersedia: %d\n",
                            productName, requestedQty, currentStock
                    )
            );
        }

        log.info("✅ Stok mencukupi");
    }

    /**
     * Update stok setelah order
     */
    private void updateStock(Order order) {
        String productName = order.getProductName();
        int quantity = order.getQuantity();

        Integer currentStock = inventory.getOrDefault(productName, 0);
        int newStock = currentStock - quantity;

        inventory.put(productName, newStock);

        log.info("📉 Stok diupdate:");
        log.info(" Produk: {}", productName);
        log.info(" Sebelum: {}", currentStock);
        log.info(" Setelah: {}", newStock);
        log.info(" Berkurang: {}", quantity);

        // Warning jika stok menipis
        if (newStock < 10) {
            log.warn("⚠ STOK MENIPIS! {} tersisa {} unit", productName, newStock);
        }
    }

    /**
     * Handler jika stok tidak cukup
     */
    private void handleInsufficientStock(Order order) {
        log.warn("⚠ Menangani stok tidak cukup untuk order: {}", order.getOrderId());

        // Dalam aplikasi nyata:
        // 1. Kirim notifikasi ke admin
        // 2. Update order status menjadi OUT_OF_STOCK
        // 3. Kirim email ke customer

        log.info("📧 Notifikasi dikirim ke admin untuk restock");
        log.info("📧 Email dikirim ke customer: {}", order.getCustomerName());
    }

    /**
     * Method untuk melihat stok (untuk testing)
     */
    public static java.util.Map<String, Integer> getInventory() {
        return new java.util.HashMap<>(inventory);
    }
}