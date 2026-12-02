package com.busbooking.service;

import com.busbooking.config.ApiException;
import com.busbooking.domain.Booking;
import com.busbooking.domain.Enums.BookingStatus;
import com.busbooking.domain.Enums.WhatsAppStatus;
import com.busbooking.dto.Dtos.BookingView;
import com.busbooking.dto.Dtos.PassengerView;
import com.busbooking.repo.Repositories.Bookings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Sends the ticket through the Meta WhatsApp Cloud API: upload the QR image, then send an approved
 * template with an image header and five body variables (name, PNR, route, departure, seats).
 */
@Service
public class WhatsAppService {
    private static final Logger log = LoggerFactory.getLogger(WhatsAppService.class);
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final Bookings bookings;
    private final TicketService tickets;
    private final TransactionTemplate tx;
    private final boolean enabled;
    private final String token;
    private final String template;
    private final String language;
    private final String countryCode;
    private final RestClient client;

    public WhatsAppService(Bookings bookings, TicketService tickets, PlatformTransactionManager txManager,
                           @Value("${app.whatsapp.enabled}") boolean enabled,
                           @Value("${app.whatsapp.api-version}") String version,
                           @Value("${app.whatsapp.phone-number-id}") String phoneNumberId,
                           @Value("${app.whatsapp.access-token}") String token,
                           @Value("${app.whatsapp.template-name}") String template,
                           @Value("${app.whatsapp.template-language}") String language,
                           @Value("${app.whatsapp.default-country-code}") String countryCode) {
        this.bookings = bookings;
        this.tickets = tickets;
        this.tx = new TransactionTemplate(txManager);
        this.enabled = enabled;
        this.token = token;
        this.template = template;
        this.language = language;
        this.countryCode = countryCode;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(15_000);
        this.client = RestClient.builder().requestFactory(factory)
                .baseUrl("https://graph.facebook.com/" + version + "/" + phoneNumberId).build();
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onBookingConfirmed(Events.BookingConfirmed event) {
        send(event.bookingId());
    }

    public WhatsAppStatus resend(Long userId, Long bookingId) {
        tx.executeWithoutResult(s -> {
            Booking b = bookings.findById(bookingId).orElseThrow(() -> ApiException.notFound("Booking"));
            if (!b.getUser().getId().equals(userId))
                throw new ApiException(HttpStatus.FORBIDDEN, "Not your booking");
            if (b.getStatus() != BookingStatus.CONFIRMED) throw ApiException.conflict("Booking is not confirmed");
        });
        return send(bookingId);
    }

    private WhatsAppStatus send(Long bookingId) {
        BookingView b = tx.execute(s -> BookingView.of(bookings.findById(bookingId).orElseThrow()));
        WhatsAppStatus status;
        try {
            if (!enabled) {
                log.info("[WhatsApp simulated] ticket {} for booking id {}", b.pnr(), bookingId);
                status = WhatsAppStatus.SIMULATED;
            } else {
                deliver(b, uploadQr(b.pnr()));
                status = WhatsAppStatus.SENT; // accepted by Meta; delivery receipts need their webhook
            }
        } catch (RuntimeException e) {
            log.warn("WhatsApp delivery failed for {}: {}", b.pnr(), e.getMessage());
            status = WhatsAppStatus.FAILED;
        }
        bookings.updateWhatsappStatus(bookingId, status);
        return status;
    }

    private String uploadQr(String pnr) {
        HttpHeaders fileHeaders = new HttpHeaders();
        fileHeaders.setContentType(MediaType.IMAGE_PNG);
        ByteArrayResource file = new ByteArrayResource(tickets.png(pnr)) {
            @Override
            public String getFilename() { return pnr + ".png"; }
        };
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("messaging_product", "whatsapp");
        form.add("type", "image/png");
        form.add("file", new HttpEntity<>(file, fileHeaders));
        Map<?, ?> response = client.post().uri("/media")
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(form).retrieve().body(Map.class);
        if (response == null || response.get("id") == null) throw new IllegalStateException("Media upload failed");
        return response.get("id").toString();
    }

    private void deliver(BookingView b, String mediaId) {
        String seats = b.passengers().stream().map(PassengerView::seatNumber).collect(Collectors.joining(", "));
        List<Map<String, String>> variables = List.of(
                text(b.passengers().get(0).name()), text(b.pnr()),
                text(b.source() + " to " + b.destination()),
                text(b.departureTime().format(WHEN)), text(seats));
        Map<String, Object> message = Map.of(
                "messaging_product", "whatsapp",
                "to", phone(b.contactPhone()),
                "type", "template",
                "template", Map.of(
                        "name", template,
                        "language", Map.of("code", language),
                        "components", List.of(
                                Map.of("type", "header", "parameters",
                                        List.of(Map.of("type", "image", "image", Map.of("id", mediaId)))),
                                Map.of("type", "body", "parameters", variables))));
        client.post().uri("/messages")
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(message).retrieve().toBodilessEntity();
    }

    private static Map<String, String> text(String value) {
        return Map.of("type", "text", "text", value);
    }

    private String phone(String raw) {
        String digits = raw.replaceAll("\\D", "");
        return digits.length() == 10 ? countryCode + digits : digits;
    }
}
