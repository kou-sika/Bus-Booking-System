package com.busbooking.service;

import com.busbooking.config.ApiException;
import com.busbooking.config.Hmac;
import com.busbooking.domain.Booking;
import com.busbooking.domain.Enums.BookingStatus;
import com.busbooking.domain.Enums.TripStatus;
import com.busbooking.domain.Trip;
import com.busbooking.dto.Dtos.BookingView;
import com.busbooking.dto.Dtos.TicketCheck;
import com.busbooking.repo.Repositories.Bookings;
import com.busbooking.repo.Repositories.Trips;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;

/** QR tickets: a signed token that can't be forged from a PNR alone. */
@Service
@Transactional
public class TicketService {
    private final Bookings bookings;
    private final Trips trips;
    private final String secret;
    private final int windowHours;
    private final Clock clock;

    public TicketService(Bookings bookings, Trips trips, @Value("${app.secret}") String secret,
                         @Value("${app.ticket.boarding-window-hours}") int windowHours, Clock clock) {
        this.bookings = bookings;
        this.trips = trips;
        this.secret = secret;
        this.windowHours = windowHours;
        this.clock = clock;
    }

    public String token(String pnr) {
        return "BTK1." + pnr + "." + Hmac.hex(secret, "ticket:" + pnr);
    }

    public byte[] qrForOwner(Long userId, Long bookingId) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> ApiException.notFound("Booking"));
        if (!booking.getUser().getId().equals(userId))
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your booking");
        if (booking.getStatus() != BookingStatus.CONFIRMED)
            throw ApiException.conflict("A ticket exists only for confirmed bookings");
        return png(booking.getPnr());
    }

    public byte[] png(String pnr) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            BitMatrix matrix = new QRCodeWriter().encode(token(pnr), BarcodeFormat.QR_CODE, 480, 480);
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("Could not create QR code", e);
        }
    }

    /** Looks at a ticket without marking anyone as boarded. */
    public TicketCheck check(String token) {
        return evaluate(find(token));
    }

    /** Marks all passengers on the ticket as boarded. A second scan is refused. */
    public TicketCheck board(String token) {
        String pnr = pnrOf(token);
        Long tripId = bookings.tripIdOfPnr(pnr).orElseThrow(() -> ApiException.notFound("Ticket"));
        trips.lockById(tripId).orElseThrow(() -> ApiException.notFound("Trip"));
        Booking booking = find(token);
        TicketCheck check = evaluate(booking);
        if (!check.valid()) return check;
        LocalDateTime now = LocalDateTime.now(clock);
        booking.getPassengers().forEach(p -> p.setBoardedAt(now));
        return new TicketCheck(true, "Boarded successfully", BookingView.of(booking));
    }

    private TicketCheck evaluate(Booking booking) {
        Trip trip = booking.getTrip();
        LocalDateTime now = LocalDateTime.now(clock);
        String problem = null;
        if (booking.getStatus() != BookingStatus.CONFIRMED) problem = "Booking is " + booking.getStatus();
        else if (trip.getStatus() != TripStatus.SCHEDULED) problem = "Trip is " + trip.getStatus();
        else if (booking.getPassengers().stream().allMatch(p -> p.getBoardedAt() != null)) problem = "Ticket already used";
        else if (now.isBefore(trip.getDepartureTime().minusHours(windowHours))) problem = "Boarding has not opened yet";
        else if (now.isAfter(trip.getArrivalTime())) problem = "Ticket has expired";
        return new TicketCheck(problem == null, problem == null ? "Valid ticket" : problem, BookingView.of(booking));
    }

    private Booking find(String token) {
        return bookings.findByPnr(pnrOf(token)).orElseThrow(() -> ApiException.notFound("Ticket"));
    }

    private String pnrOf(String token) {
        String[] parts = token.trim().split("\\.");
        if (parts.length != 3 || !Hmac.matches(token(parts[1]), token.trim()))
            throw ApiException.bad("Invalid or forged ticket");
        return parts[1];
    }
}
