package com.busbooking.web;

import com.busbooking.config.ApiException;
import com.busbooking.dto.Dtos.*;
import com.busbooking.service.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Customer booking, payment, refund and ticket endpoints, plus conductor verification. */
@RestController
@RequestMapping("/api")
public class BookingController {
    private final BookingService bookings;
    private final PaymentService payments;
    private final PaymentGateway gateway;
    private final RefundService refunds;
    private final TicketService tickets;
    private final WhatsAppService whatsapp;
    private final ObjectMapper json;

    public BookingController(BookingService bookings, PaymentService payments, PaymentGateway gateway,
                             RefundService refunds, TicketService tickets, WhatsAppService whatsapp,
                             ObjectMapper json) {
        this.bookings = bookings;
        this.payments = payments;
        this.gateway = gateway;
        this.refunds = refunds;
        this.tickets = tickets;
        this.whatsapp = whatsapp;
        this.json = json;
    }

    @PostMapping("/bookings")
    BookingView hold(@AuthenticationPrincipal Long userId, @Valid @RequestBody BookingRequest body) {
        return bookings.hold(userId, body);
    }

    @GetMapping("/bookings")
    List<BookingView> mine(@AuthenticationPrincipal Long userId) { return bookings.mine(userId); }

    @GetMapping("/bookings/{id}")
    BookingView get(@AuthenticationPrincipal Long userId, @PathVariable Long id) { return bookings.get(userId, id); }

    @GetMapping("/bookings/{id}/refund-quote")
    RefundQuote quote(@AuthenticationPrincipal Long userId, @PathVariable Long id) { return bookings.quote(userId, id); }

    @PostMapping("/bookings/{id}/cancel")
    BookingView cancel(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                       @RequestBody CancelRequest body) {
        return bookings.cancel(userId, id, body.reason());
    }

    @GetMapping("/bookings/{id}/refunds")
    List<RefundView> refunds(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        bookings.get(userId, id); // ownership check
        return refunds.forBooking(id);
    }

    @GetMapping(value = "/bookings/{id}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    byte[] qr(@AuthenticationPrincipal Long userId, @PathVariable Long id) { return tickets.qrForOwner(userId, id); }

    @PostMapping("/bookings/{id}/whatsapp")
    Map<String, String> resend(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return Map.of("status", whatsapp.resend(userId, id).name());
    }

    @PostMapping("/payments/order")
    OrderResponse order(@AuthenticationPrincipal Long userId, @Valid @RequestBody OrderRequest body) {
        return payments.createOrder(userId, body.bookingId());
    }

    @PostMapping("/payments/verify")
    BookingView verify(@AuthenticationPrincipal Long userId, @Valid @RequestBody VerifyPayment body) {
        return payments.verify(userId, body);
    }

    /** Razorpay "payment.captured" webhook. The signature covers the raw body. */
    @PostMapping("/payments/webhook")
    void webhook(@RequestBody String raw,
                 @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        if (!gateway.validWebhook(raw, signature)) throw ApiException.bad("Invalid webhook signature");
        try {
            JsonNode root = json.readTree(raw);
            if (!"payment.captured".equals(root.path("event").asText())) return;
            JsonNode payment = root.path("payload").path("payment").path("entity");
            payments.captured(payment.path("order_id").asText(), payment.path("id").asText());
        } catch (JsonProcessingException e) {
            throw ApiException.bad("Invalid webhook body");
        }
    }

    @PostMapping("/tickets/check")
    TicketCheck check(@Valid @RequestBody TicketToken body) { return tickets.check(body.token()); }

    @PostMapping("/tickets/board")
    TicketCheck board(@Valid @RequestBody TicketToken body) { return tickets.board(body.token()); }
}
