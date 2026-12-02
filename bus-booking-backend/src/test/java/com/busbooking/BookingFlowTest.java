package com.busbooking;

import com.busbooking.config.ApiException;
import com.busbooking.domain.Enums.*;
import com.busbooking.dto.Dtos.*;
import com.busbooking.repo.Repositories.*;
import com.busbooking.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** End to end against an in-memory database: hold, pay, board, and the double-booking guard. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:test;DB_CLOSE_DELAY=-1",
        "app.payment.mode=mock", "app.whatsapp.enabled=false"})
class BookingFlowTest {
    @Autowired BookingService bookings;
    @Autowired PaymentService payments;
    @Autowired TicketService tickets;
    @Autowired TripService trips;
    @Autowired Users users;

    @Test
    void holdPayAndBoard() {
        Long userId = users.findByEmailIgnoreCase("user@bus.com").orElseThrow().getId();
        TripView trip = trips.search("Bengaluru", "Chennai", LocalDate.now().plusDays(2)).get(0);
        TripDetail detail = trips.detail(trip.id());
        Long boarding = detail.points().stream().filter(p -> p.type() == PointType.BOARDING).findFirst().orElseThrow().id();
        Long dropping = detail.points().stream().filter(p -> p.type() == PointType.DROPPING).findFirst().orElseThrow().id();
        BookingRequest request = new BookingRequest(trip.id(), boarding, dropping, "9000000003",
                List.of(new PassengerRequest(detail.seats().get(0).tripSeatId(), "Asha", 30, Gender.FEMALE)));

        BookingView held = bookings.hold(userId, request);
        assertEquals(BookingStatus.PENDING_PAYMENT, held.status());
        assertThrows(ApiException.class, () -> bookings.hold(userId, request), "seat is already held");

        OrderResponse order = payments.createOrder(userId, held.id());
        VerifyPayment paid = new VerifyPayment(order.orderId(), "pay_mock_1", null);
        assertEquals(BookingStatus.CONFIRMED, payments.verify(userId, paid).status());
        assertEquals(BookingStatus.CONFIRMED, payments.verify(userId, paid).status(), "verify is idempotent");

        String token = tickets.token(held.pnr());
        assertTrue(tickets.board(token).valid());
        assertFalse(tickets.board(token).valid(), "a ticket cannot be used twice");
        assertThrows(ApiException.class, () -> tickets.check(token + "0"));
    }
}
