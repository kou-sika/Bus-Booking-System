package com.busbooking.service;

import com.busbooking.config.ApiException;
import com.busbooking.domain.*;
import com.busbooking.domain.Enums.*;
import com.busbooking.dto.Dtos.*;
import com.busbooking.repo.Repositories.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class PaymentService {
    private final Payments payments;
    private final Bookings bookings;
    private final Trips trips;
    private final TripSeats tripSeats;
    private final PaymentGateway gateway;
    private final RefundService refunds;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public PaymentService(Payments payments, Bookings bookings, Trips trips, TripSeats tripSeats,
                          PaymentGateway gateway, RefundService refunds, ApplicationEventPublisher events, Clock clock) {
        this.payments = payments;
        this.bookings = bookings;
        this.trips = trips;
        this.tripSeats = tripSeats;
        this.gateway = gateway;
        this.refunds = refunds;
        this.events = events;
        this.clock = clock;
    }

    /** Step 2: create a gateway order. The amount always comes from the server. */
    public OrderResponse createOrder(Long userId, Long bookingId) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> ApiException.notFound("Booking"));
        requireOwner(booking, userId);
        LocalDateTime now = LocalDateTime.now(clock);
        if (booking.getStatus() != BookingStatus.PENDING_PAYMENT || booking.getExpiresAt().isBefore(now))
            throw ApiException.conflict("This booking is no longer awaiting payment");
        Payment payment = payments.findByBookingId(bookingId).stream()
                .filter(p -> p.getStatus() == PaymentStatus.CREATED).findFirst()
                .orElseGet(() -> payments.save(new Payment(booking,
                        gateway.createOrder(booking.getTotalAmount(), booking.getPnr()),
                        booking.getTotalAmount(), now)));
        return new OrderResponse(gateway.mode(), gateway.keyId(), payment.getOrderId(),
                PaymentGateway.paise(payment.getAmount()), "INR");
    }

    /** Step 3: verify the checkout signature and confirm the booking. Safe to call more than once. */
    public BookingView verify(Long userId, VerifyPayment r) {
        Booking booking = lockAndLoad(r.orderId());
        requireOwner(booking, userId);
        if (!gateway.validPayment(r.orderId(), r.paymentId(), r.signature()))
            throw ApiException.bad("Payment verification failed");
        confirm(booking, r.orderId(), r.paymentId());
        return BookingView.of(booking);
    }

    /** Called from the signed webhook, covering customers who close the browser after paying. */
    public void captured(String orderId, String paymentId) {
        if (payments.bookingIdOfOrder(orderId).isEmpty()) return;
        confirm(lockAndLoad(orderId), orderId, paymentId);
    }

    private void confirm(Booking booking, String orderId, String paymentId) {
        Payment payment = payments.findByOrderId(orderId).orElseThrow(() -> ApiException.notFound("Payment"));
        if (payment.getStatus() != PaymentStatus.CREATED) return; // already handled
        payment.succeed(paymentId);

        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            refunds.request(payment, payment.getAmount(), "Duplicate payment");
            return;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        Trip trip = booking.getTrip();
        List<Long> wanted = booking.getPassengers().stream().map(Passenger::getTripSeatId).toList();
        List<TripSeat> seats = tripSeats.findAllById(wanted);
        boolean seatsFree = seats.size() == wanted.size() && seats.stream().allMatch(s ->
                booking.getId().equals(s.getBookingId()) || s.effectiveStatus(now) == SeatStatus.AVAILABLE);
        boolean open = booking.getStatus() != BookingStatus.CANCELLED
                && trip.getStatus() == TripStatus.SCHEDULED && trip.getDepartureTime().isAfter(now);

        if (open && seatsFree) {
            booking.setStatus(BookingStatus.CONFIRMED);
            seats.forEach(s -> s.book(booking.getId()));
            events.publishEvent(new Events.BookingConfirmed(booking.getId()));
        } else {
            // Money arrived but the seats can't be given: refund in full.
            if (booking.getStatus() == BookingStatus.PENDING_PAYMENT) booking.setStatus(BookingStatus.EXPIRED);
            tripSeats.findByBookingId(booking.getId()).forEach(TripSeat::release);
            refunds.request(payment, payment.getAmount(), "Paid after the seats were released");
        }
        events.publishEvent(new Events.SeatsChanged(trip.getId()));
    }

    private Booking lockAndLoad(String orderId) {
        Long bookingId = payments.bookingIdOfOrder(orderId).orElseThrow(() -> ApiException.notFound("Order"));
        Long tripId = bookings.tripIdOf(bookingId).orElseThrow(() -> ApiException.notFound("Booking"));
        trips.lockById(tripId).orElseThrow(() -> ApiException.notFound("Trip"));
        return bookings.findById(bookingId).orElseThrow(() -> ApiException.notFound("Booking"));
    }

    private void requireOwner(Booking booking, Long userId) {
        if (!booking.getUser().getId().equals(userId))
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your booking");
    }
}
