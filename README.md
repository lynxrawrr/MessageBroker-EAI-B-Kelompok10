# 🛠️ Prasyarat (Prerequisites)

Sebelum menjalankan aplikasi ini, pastikan sistem Anda memiliki:

1. **Java Development Kit (JDK)** minimal versi 17
2. **Apache Maven**
3. **RabbitMQ** berjalan di lokal:
   - Port `5672` → broker
   - Port `15672` → management console

### 🐳 Rekomendasi: Jalankan RabbitMQ via Docker

```bash
docker run -d \
  --name rabbitmq \
  -p 5672:5672 \
  -p 15672:15672 \
  rabbitmq:3-management
```

## 🚀 Cara Instalasi dan Build

1. Clone repository atau buka folder project
2. Buka terminal di root directory project

Karena unit test bawaan Spring Boot bisa mengalami error terkait koneksi RabbitMQ lokal, lakukan build tanpa test:

```bash
mvn clean install -DskipTests
```

Jika berhasil, akan muncul:
**BUILD SUCCESS**

## 🏃‍♂️ Cara Menjalankan Aplikasi

Setelah build selesai, jalankan aplikasi:

```bash
mvn spring-boot:run
```

Aplikasi akan berjalan di:
[http://localhost:8080](http://localhost:8080)

Saat pertama kali dijalankan, Spring AMQP akan otomatis membuat:

- Exchange
- Queues
- Bindings

di dalam RabbitMQ.

## 🧪 Cara Pengujian (Testing via API)

Gunakan Postman atau cURL.

### 1️⃣ Membuat Pesanan Baru (Happy Path)

**Endpoint:**
`POST http://localhost:8080/api/order`

**Headers:**
`Content-Type: application/json`

**Body:**

```json
{
  "customerName": "John Doe",
  "productName": "Laptop ASUS",
  "quantity": 1,
  "price": 15000000
}
```

**Ekspektasi:**

- `PaymentConsumer` memproses pembayaran
- `InventoryConsumer` update stok
- `EmailConsumer` kirim notifikasi

Semua berjalan secara asynchronous (bersamaan).

### 2️⃣ Menguji Error Validation & DLQ

Kirim request dengan quantity tidak valid:

```json
{
  "customerName": "Error Test",
  "productName": "Laptop ASUS",
  "quantity": 0,
  "price": 15000000
}
```

**Ekspektasi:**

- `PaymentConsumer` reject message
- Message tidak di-requeue
- Message masuk ke Dead Letter Queue (DLQ)

## 📊 Monitoring & Actuator

### 🔍 Health Check

[http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)

### 📈 Metrics

[http://localhost:8080/actuator/metrics](http://localhost:8080/actuator/metrics)

## 🐇 RabbitMQ Management Console

Akses melalui browser:
[http://localhost:15672](http://localhost:15672)

**Login:**

- Username: `guest`
- Password: `guest`

Di sini kamu bisa:

- Melihat queue
- Monitor message
- Debug DLQ
- Tracking flow Pub-Sub

## 🧠 Arsitektur Singkat

```
[Client]
   ↓
[OrderController]
   ↓
[OrderProducer]
   ↓
[RabbitMQ Fanout Exchange]
   ↓        ↓        ↓
[Payment] [Inventory] [Email]
```

- Semua consumer menerima message yang sama
- Tidak saling bergantung
- Fully asynchronous

## 💡 Catatan

- Sistem ini menggunakan pendekatan event-driven architecture
- Mudah di-scale dengan menambahkan consumer baru
- Mendukung loose coupling antar service

## 🔥 Future Improvements

- Retry mechanism (exponential backoff)
- Dead Letter Exchange (DLX) advanced handling
- Distributed tracing (Zipkin / OpenTelemetry)
- Database integration (real persistence)
- Circuit breaker (Resilience4j)
