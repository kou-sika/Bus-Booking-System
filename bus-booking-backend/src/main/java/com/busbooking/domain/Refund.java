package com.busbooking.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
public class Refund {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) private Payment payment;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal amount;
    /** Cancellation charge withheld from the amount paid. */
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal deduction;
    private String reason;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Enums.RefundStatus status = Enums.RefundStatus.REQUESTED;
    private String gatewayRefundId;
    private String note;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;

    public Refund() {}
    public Refund(Payment payment, BigDecimal amount, BigDecimal deduction, String reason, LocalDateTime createdAt) {
        this.payment = payment; this.amount = amount; this.deduction = deduction;
        this.reason = reason; this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Payment getPayment() { return payment; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getDeduction() { return deduction; }
    public String getReason() { return reason; }
    public Enums.RefundStatus getStatus() { return status; }
    public String getGatewayRefundId() { return gatewayRefundId; }
    public String getNote() { return note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getProcessedAt() { return processedAt; }
    public void setStatus(Enums.RefundStatus status) { this.status = status; }
    public void setNote(String note) { this.note = note; }
    public void processed(String gatewayRefundId, LocalDateTime at) {
        this.status = Enums.RefundStatus.PROCESSED; this.gatewayRefundId = gatewayRefundId;
        this.processedAt = at; this.note = null;
    }
}
