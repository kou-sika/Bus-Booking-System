package com.busbooking.service;

import com.busbooking.config.ApiException;
import com.busbooking.domain.*;
import com.busbooking.domain.Enums.*;
import com.busbooking.dto.Dtos.*;
import com.busbooking.repo.Repositories.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class BookingService {
    private static final String PNR_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random = new SecureRandom();

    private final Trips trips;
    private final TripSeats tripSeats;
    private final Bookings bookings;
    private final BoardingPoints points;
    private final Users users;
    private final RefundService refunds;
    private final ApplicationEventPublisher events;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final int holdMinutes;
    private final int maxSeats;
    private final int maxPending;

    public BookingService(Trips trips, TripSeats tripSeats, Bookings bookings, BoardingPoints points, Users users,
                          RefundService refunds, ApplicationEventPublisher events,
                          PlatformTransactionManager txManager, Clock clock,
                          @Value("${app.booking.hold-minutes}") int holdMinutes,
                          @Value("${app.booking.max-seats}") int maxSeats,
                          @Value("${app.booking.max-pending}") int maxPending) {
        this.trips = trips;
        this.tripSeats = tripSeats;
        this.bookings = bookings;
        this.points = points;
        this.users = users;
        this.refunds = refunds;
        this.events = events;
        this.tx = new TransactionTemplate(txManager);
        this.clock = clock;
        this.holdMinutes = holdMinutes;
        this.maxSeats = maxSeats;
        this.maxPending = maxPending;
    }

    /** Step 1 of online booking: hold the chosen seats until payment or expiry. */
    public BookingView hold(Long userId, BookingRequest r) {
        Trip trip = trips.lockById(r.tripId()).orElseThrow(() -> ApiException.notFound("Trip"));
        LocalDateTime now = LocalDateTime.now(clock);
        if (trip.getStatus() != TripStatus.SCHEDULED || !trip.getDepartureTime().isAfter(now))
            throw ApiException.conflict("Booking is closed for this trip");
        if (r.passengers().size() > maxSeats) throw ApiException.bad("At most " + maxSeats + " seats per booking");
        if (bookings.countByUserIdAndStatusAndExpiresAtAfter(userId, BookingStatus.PENDING_PAYMENT, now) >= maxPending)
            throw ApiException.conflict("Complete or cancel your unpaid bookings first");

        BoardingPoint boarding = point(r.boardingPointId(), trip, PointType.BOARDING);
        BoardingPoint dropping = point(r.droppingPointId(), trip, PointType.DROPPING);
        if (dropping.getOffsetMinutes() <= boarding.getOffsetMinutes())
            throw ApiException.bad("Dropping point must come after the boarding point");

        Map<Long, TripSeat> inventory = tripSeats.findByTripId(trip.getId()).stream()
                .collect(Collectors.toMap(TripSeat::getId, Function.identity()));
        Set<Long> chosen = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        for (PassengerRequest p : r.passengers()) {
            TripSeat seat = inventory.get(p.tripSeatId());
            if (seat == null) throw ApiException.bad("Seat does not belong to this trip");
            if (!chosen.add(p.tripSeatId())) throw ApiException.bad("The same seat was selected twice");
            String number = seat.getSeat().getSeatNumber();
            if (seat.effectiveStatus(now) != SeatStatus.AVAILABLE)
                throw ApiException.conflict("Seat " + number + " was just taken. Please pick another.");
            if (seat.getSeat().isLadiesOnly() && p.gender() != Gender.FEMALE)
                throw ApiException.bad("Seat " + number + " is reserved for women");
            total = total.add(seat.getFare());
        }

        User user = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
        LocalDateTime expires = now.plusMinutes(holdMinutes);
        Booking booking = new Booking(newPnr(), user, trip, boarding, dropping, r.contactPhone(), total, now, expires);
        for (PassengerRequest p : r.passengers()) {
            TripSeat seat = inventory.get(p.tripSeatId());
            booking.getPassengers().add(new Passenger(booking, seat.getId(), seat.getSeat().getSeatNumber(),
                    p.name().trim(), p.age(), p.gender(), seat.getFare()));
        }
        bookings.save(booking);
        chosen.forEach(id -> inventory.get(id).hold(booking.getId(), expires));
        events.publishEvent(new Events.SeatsChanged(trip.getId()));
        return BookingView.of(booking);
    }

    public List<BookingView> mine(Long userId) {
        return bookings.findByUserIdOrderByCreatedAtDesc(userId).stream().map(BookingView::of).toList();
    }

    public List<BookingView> recent() {
        return bookings.findTop200ByOrderByCreatedAtDesc().stream().map(BookingView::of).toList();
    }

    public BookingView get(Long userId, Long bookingId) {
        return BookingView.of(owned(userId, bookingId));
    }

    public RefundQuote quote(Long userId, Long bookingId) {
        Booking booking = owned(userId, bookingId);
        if (booking.getStatus() != BookingStatus.CONFIRMED) throw ApiException.conflict("Booking is not confirmed");
        return refunds.quote(booking);
    }

    /** Passenger cancellation of a whole booking. */
    public BookingView cancel(Long userId, Long bookingId, String reason) {
        lockTripOf(bookingId);
        Booking booking = owned(userId, bookingId);
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            if (booking.getTrip().getStatus() != TripStatus.SCHEDULED
                    || booking.getPassengers().stream().anyMatch(p -> p.getBoardedAt() != null))
                throw ApiException.conflict("This ticket can no longer be cancelled");
            refunds.requestByPolicy(booking, reason == null || reason.isBlank() ? "Cancelled by passenger" : reason);
        } else if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw ApiException.conflict("Booking is already " + booking.getStatus());
        }
        booking.setStatus(BookingStatus.CANCELLED);
        release(booking);
        return BookingView.of(booking);
    }

    /** Returns seats from unpaid bookings to sale. Each booking gets its own transaction. */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    @Scheduled(fixedDelay = 30_000)
    public void expireUnpaid() {
        for (Long id : bookings.idsExpired(BookingStatus.PENDING_PAYMENT, LocalDateTime.now(clock))) {
            tx.executeWithoutResult(status -> {
                lockTripOf(id);
                Booking booking = bookings.findById(id).orElseThrow();
                if (booking.getStatus() != BookingStatus.PENDING_PAYMENT) return;
                booking.setStatus(BookingStatus.EXPIRED);
                release(booking);
            });
        }
    }

    private void release(Booking booking) {
        tripSeats.findByBookingId(booking.getId()).forEach(TripSeat::release);
        events.publishEvent(new Events.SeatsChanged(booking.getTrip().getId()));
    }

    private void lockTripOf(Long bookingId) {
        Long tripId = bookings.tripIdOf(bookingId).orElseThrow(() -> ApiException.notFound("Booking"));
        trips.lockById(tripId).orElseThrow(() -> ApiException.notFound("Trip"));
    }

    private Booking owned(Long userId, Long bookingId) {
        Booking booking = bookings.findById(bookingId).orElseThrow(() -> ApiException.notFound("Booking"));
        if (!booking.getUser().getId().equals(userId))
            throw new ApiException(HttpStatus.FORBIDDEN, "Not your booking");
        return booking;
    }

    private BoardingPoint point(Long id, Trip trip, PointType type) {
        return points.findById(id)
                .filter(p -> p.isActive() && p.getType() == type
                        && p.getRoute().getId().equals(trip.getRoute().getId()))
                .orElseThrow(() -> ApiException.bad("Invalid " + type.name().toLowerCase() + " point"));
    }

    private String newPnr() {
        String pnr;
        do {
            StringBuilder sb = new StringBuilder("BT");
            for (int i = 0; i < 8; i++) sb.append(PNR_CHARS.charAt(random.nextInt(PNR_CHARS.length())));
            pnr = sb.toString();
        } while (bookings.findByPnr(pnr).isPresent());
        return pnr;
    }
}
