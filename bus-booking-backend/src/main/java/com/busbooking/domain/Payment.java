package com.busbooking.domain;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private Booking booking;
    @Column(nullable = false, unique = true) private String orderId;
    private String gatewayPaymentId;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private Enums.PaymentStatus status = Enums.PaymentStatus.CREATED;
    private LocalDateTime createdAt;

    public Payment() {}
    public Payment(Booking booking, String orderId, BigDecimal amount, LocalDateTime createdAt) {
        this.booking = booking; this.orderId = orderId; this.amount = amount; this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Booking getBooking() { return booking; }
    public String getOrderId() { return orderId; }
    public String getGatewayPaymentId() { return gatewayPaymentId; }
    public BigDecimal getAmount() { return amount; }
    public Enums.PaymentStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setStatus(Enums.PaymentStatus status) { this.status = status; }
    public void succeed(String gatewayPaymentId) {
        this.gatewayPaymentId = gatewayPaymentId; this.status = Enums.PaymentStatus.SUCCESS;
    }
}
