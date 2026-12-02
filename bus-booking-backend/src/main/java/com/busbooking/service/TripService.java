package com.busbooking.service;

import com.busbooking.config.ApiException;
import com.busbooking.domain.*;
import com.busbooking.domain.Enums.*;
import com.busbooking.dto.Dtos.*;
import com.busbooking.repo.Repositories.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional
public class TripService {
    private final Trips trips;
    private final TripSeats tripSeats;
    private final Seats seats;
    private final Bookings bookings;
    private final BoardingPoints points;
    private final FleetService fleet;
    private final RefundService refunds;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public TripService(Trips trips, TripSeats tripSeats, Seats seats, Bookings bookings, BoardingPoints points,
                       FleetService fleet, RefundService refunds, ApplicationEventPublisher events, Clock clock) {
        this.trips = trips;
        this.tripSeats = tripSeats;
        this.seats = seats;
        this.bookings = bookings;
        this.points = points;
        this.fleet = fleet;
        this.refunds = refunds;
        this.events = events;
        this.clock = clock;
    }

    public List<TripView> search(String source, String destination, LocalDate date) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime from = date.atStartOfDay();
        if (from.isBefore(now)) from = now;
        return trips.search(source.trim(), destination.trim(), from, date.plusDays(1).atStartOfDay(),
                        TripStatus.SCHEDULED)
                .stream().map(this::view).toList();
    }

    public TripDetail detail(Long tripId) {
        Trip trip = trips.findById(tripId).orElseThrow(() -> ApiException.notFound("Trip"));
        LocalDateTime now = LocalDateTime.now(clock);
        List<TripSeatView> seatViews = tripSeats.findByTripId(tripId).stream().map(ts -> {
            Seat s = ts.getSeat();
            return new TripSeatView(ts.getId(), s.getSeatNumber(), s.getDeck(), s.getRowNo(), s.getColNo(),
                    s.isSleeper(), s.isLadiesOnly(), ts.getFare(), ts.effectiveStatus(now));
        }).sorted(Comparator.comparing(TripSeatView::deck).thenComparingInt(TripSeatView::rowNo)
                .thenComparingInt(TripSeatView::colNo)).toList();
        List<PointView> pointViews = points.findByRouteIdOrderByOffsetMinutes(trip.getRoute().getId())
                .stream().filter(BoardingPoint::isActive).map(PointView::of).toList();
        return new TripDetail(view(trip), seatViews, pointViews);
    }

    public List<AdminTripView> upcoming() {
        return trips.findByDepartureTimeAfterOrderByDepartureTime(LocalDateTime.now(clock).minusDays(1))
                .stream().map(this::adminView).toList();
    }

    public AdminTripView schedule(TripRequest r) {
        Route route = fleet.route(r.routeId());
        Bus bus = fleet.bus(r.busId());
        Driver driver = fleet.driver(r.driverId());
        if (!route.isActive() || !bus.isActive()) throw ApiException.bad("Route and bus must be active");
        if (!r.departureTime().isAfter(LocalDateTime.now(clock))) throw ApiException.bad("Departure must be in the future");

        Trip trip = new Trip(route, bus, driver, r.departureTime(), r.baseFare());
        if (trips.countBusOverlaps(bus.getId(), trip.getDepartureTime(), trip.getArrivalTime(), TripStatus.CANCELLED) > 0)
            throw ApiException.conflict("This bus already has a trip in that time window");
        checkDriver(driver, trip, -1L);
        trips.save(trip);

        List<TripSeat> inventory = seats.findByBusIdOrderByDeckAscRowNoAscColNoAsc(bus.getId()).stream()
                .filter(Seat::isActive)
                .map(s -> new TripSeat(trip, s, r.baseFare().add(s.getSurcharge())))
                .toList();
        if (inventory.isEmpty()) throw ApiException.bad("This bus has no active seats");
        tripSeats.saveAll(inventory);
        return adminView(trip);
    }

    public AdminTripView assignDriver(Long tripId, Long driverId) {
        Trip trip = lockScheduled(tripId);
        Driver driver = fleet.driver(driverId);
        checkDriver(driver, trip, tripId);
        trip.setDriver(driver);
        return adminView(trip);
    }

    /** Operator cancellation: every paid booking gets a full refund request. */
    public AdminTripView cancel(Long tripId) {
        Trip trip = lockScheduled(tripId);
        trip.setStatus(TripStatus.CANCELLED);
        for (Booking booking : bookings.findByTripId(tripId)) {
            if (booking.getStatus() == BookingStatus.CONFIRMED) refunds.requestFull(booking, "Trip cancelled by operator");
            if (booking.getStatus() == BookingStatus.CONFIRMED || booking.getStatus() == BookingStatus.PENDING_PAYMENT)
                booking.setStatus(BookingStatus.CANCELLED);
        }
        tripSeats.findByTripId(tripId).forEach(TripSeat::release);
        events.publishEvent(new Events.SeatsChanged(tripId));
        return adminView(trip);
    }

    public AdminTripView complete(Long tripId) {
        Trip trip = lockScheduled(tripId);
        if (trip.getArrivalTime().isAfter(LocalDateTime.now(clock)))
            throw ApiException.bad("Trip has not reached its arrival time yet");
        trip.setStatus(TripStatus.COMPLETED);
        return adminView(trip);
    }

    private Trip lockScheduled(Long tripId) {
        Trip trip = trips.lockById(tripId).orElseThrow(() -> ApiException.notFound("Trip"));
        if (trip.getStatus() != TripStatus.SCHEDULED) throw ApiException.conflict("Trip is " + trip.getStatus());
        return trip;
    }

    private void checkDriver(Driver driver, Trip trip, Long ignoreTripId) {
        if (driver.getStatus() != DriverStatus.ACTIVE) throw ApiException.bad("Driver is not active");
        if (driver.getLicenseExpiry().isBefore(trip.getArrivalTime().toLocalDate()))
            throw ApiException.bad("Driver's licence expires before the trip ends");
        if (trips.countDriverOverlaps(driver.getId(), trip.getDepartureTime(), trip.getArrivalTime(),
                TripStatus.CANCELLED, ignoreTripId) > 0)
            throw ApiException.conflict("Driver is already assigned to a trip in that time window");
    }

    private TripView view(Trip t) {
        LocalDateTime now = LocalDateTime.now(clock);
        long available = tripSeats.findByTripId(t.getId()).stream()
                .filter(s -> s.effectiveStatus(now) == SeatStatus.AVAILABLE).count();
        Bus b = t.getBus();
        return new TripView(t.getId(), RouteView.of(t.getRoute()), b.getName(), b.getRegistrationNo(),
                b.isAirConditioned(), b.getLayoutType(), t.getDepartureTime(), t.getArrivalTime(),
                t.getBaseFare(), t.getStatus(), available);
    }

    private AdminTripView adminView(Trip t) {
        return new AdminTripView(view(t), t.getDriver().getId(), t.getDriver().getName());
    }
}
