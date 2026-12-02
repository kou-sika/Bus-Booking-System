package com.busbooking.service;

import com.busbooking.config.ApiException;
import com.busbooking.domain.*;
import com.busbooking.domain.Enums.*;
import com.busbooking.dto.Dtos.*;
import com.busbooking.repo.Repositories.Payments;
import com.busbooking.repo.Repositories.Refunds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class RefundService {
    private static final Logger log = LoggerFactory.getLogger(RefundService.class);

    private final Refunds refunds;
    private final Payments payments;
    private final PaymentGateway gateway;
    private final TransactionTemplate tx;
    private final Clock clock;

    public RefundService(Refunds refunds, Payments payments, PaymentGateway gateway,
                         PlatformTransactionManager txManager, Clock clock) {
        this.refunds = refunds;
        this.payments = payments;
        this.gateway = gateway;
        this.tx = new TransactionTemplate(txManager);
        this.clock = clock;
    }

    public RefundQuote quote(Booking booking) {
        int percent = RefundPolicy.percent(LocalDateTime.now(clock), booking.getTrip().getDepartureTime());
        if (percent < 0) throw ApiException.conflict("Cancellation closes 2 hours before departure");
        BigDecimal paid = booking.getTotalAmount();
        BigDecimal amount = paid.multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new RefundQuote(paid, percent, amount, paid.subtract(amount));
    }

    // The request* methods join the caller's transaction.
    void requestByPolicy(Booking booking, String reason) {
        RefundQuote q = quote(booking);
        paidPayment(booking).ifPresent(p -> save(p, q.refundAmount(), q.deduction(), reason));
    }

    void requestFull(Booking booking, String reason) {
        paidPayment(booking).ifPresent(p -> save(p, p.getAmount(), BigDecimal.ZERO, reason));
    }

    void request(Payment payment, BigDecimal amount, String reason) {
        save(payment, amount, payment.getAmount().subtract(amount), reason);
    }

    public List<RefundView> all() {
        return tx.execute(s -> refunds.findAllByOrderByCreatedAtDesc().stream().map(RefundView::of).toList());
    }

    public List<RefundView> forBooking(Long bookingId) {
        return tx.execute(s -> refunds.findByPaymentBookingId(bookingId).stream().map(RefundView::of).toList());
    }

    /**
     * Admin approval. The gateway call runs outside any database transaction:
     * mark PROCESSING, call the gateway, record the outcome.
     */
    public RefundView approve(Long id) {
        record Job(String paymentId, BigDecimal amount) {}
        Job job = tx.execute(s -> {
            Refund r = lock(id);
            if (r.getStatus() != RefundStatus.REQUESTED && r.getStatus() != RefundStatus.FAILED)
                throw ApiException.conflict("Refund is " + r.getStatus());
            r.setStatus(RefundStatus.PROCESSING);
            return new Job(r.getPayment().getGatewayPaymentId(), r.getAmount());
        });
        try {
            String gatewayId = gateway.refund(job.paymentId(), job.amount());
            return tx.execute(s -> {
                Refund r = lock(id);
                r.processed(gatewayId, LocalDateTime.now(clock));
                Payment p = r.getPayment();
                p.setStatus(r.getAmount().compareTo(p.getAmount()) >= 0
                        ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED);
                return RefundView.of(r);
            });
        } catch (RestClientResponseException e) {
            log.warn("Refund {} rejected by gateway: {}", id, e.getStatusCode());
            // A definite 4xx rejection is safe to retry; a 5xx outcome is unknown.
            boolean rejected = e.getStatusCode().is4xxClientError();
            return outcome(id, rejected ? RefundStatus.FAILED : RefundStatus.PROCESSING,
                    rejected ? "Gateway rejected the refund" : "Unknown outcome: check the gateway dashboard");
        } catch (RestClientException e) {
            log.warn("Refund {} got no response", id, e);
            return outcome(id, RefundStatus.PROCESSING, "Unknown outcome: check the gateway dashboard");
        }
    }

    public RefundView reject(Long id) {
        return tx.execute(s -> {
            Refund r = lock(id);
            if (r.getStatus() != RefundStatus.REQUESTED && r.getStatus() != RefundStatus.FAILED)
                throw ApiException.conflict("Refund is " + r.getStatus());
            r.setStatus(RefundStatus.REJECTED);
            return RefundView.of(r);
        });
    }

    private RefundView outcome(Long id, RefundStatus status, String note) {
        return tx.execute(s -> {
            Refund r = lock(id);
            r.setStatus(status);
            r.setNote(note);
            return RefundView.of(r);
        });
    }

    private Refund lock(Long id) {
        return refunds.lockById(id).orElseThrow(() -> ApiException.notFound("Refund"));
    }

    private java.util.Optional<Payment> paidPayment(Booking booking) {
        // Duplicate or late payments already carry their own refund request, so skip those.
        var claimed = refunds.findByPaymentBookingId(booking.getId()).stream()
                .map(r -> r.getPayment().getId()).collect(java.util.stream.Collectors.toSet());
        return payments.findByBookingId(booking.getId()).stream()
                .filter(p -> p.getStatus() == PaymentStatus.SUCCESS && !claimed.contains(p.getId()))
                .min(java.util.Comparator.comparing(Payment::getId));
    }

    private void save(Payment payment, BigDecimal amount, BigDecimal deduction, String reason) {
        if (amount.signum() > 0)
            refunds.save(new Refund(payment, amount, deduction, reason, LocalDateTime.now(clock)));
    }
}
