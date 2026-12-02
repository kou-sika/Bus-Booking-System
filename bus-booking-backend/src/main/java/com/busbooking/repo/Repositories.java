package com.busbooking.repo;

import com.busbooking.domain.*;
import com.busbooking.domain.Enums.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public final class Repositories {
    private Repositories() {}

    public interface Users extends JpaRepository<User, Long> {
        Optional<User> findByEmailIgnoreCase(String email);
    }

    public interface Routes extends JpaRepository<Route, Long> {
        List<Route> findByActiveTrueOrderBySourceAscDestinationAsc();
    }

    public interface BoardingPoints extends JpaRepository<BoardingPoint, Long> {
        List<BoardingPoint> findByRouteIdOrderByOffsetMinutes(Long routeId);
    }

    public interface Buses extends JpaRepository<Bus, Long> {}

    public interface Seats extends JpaRepository<Seat, Long> {
        List<Seat> findByBusIdOrderByDeckAscRowNoAscColNoAsc(Long busId);
        void deleteByBusId(Long busId);
    }

    public interface Drivers extends JpaRepository<Driver, Long> {}

    public interface Trips extends JpaRepository<Trip, Long> {
        /** Row lock that serialises every seat/booking change on one trip. */
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("select t from Trip t where t.id = :id")
        Optional<Trip> lockById(@Param("id") Long id);

        @Query("select t from Trip t where lower(t.route.source) = lower(:source) " +
               "and lower(t.route.destination) = lower(:destination) " +
               "and t.departureTime >= :from and t.departureTime < :to " +
               "and t.status = :status order by t.departureTime")
        List<Trip> search(@Param("source") String source, @Param("destination") String destination,
                          @Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                          @Param("status") TripStatus status);

        List<Trip> findByDepartureTimeAfterOrderByDepartureTime(LocalDateTime after);

        boolean existsByBusId(Long busId);

        @Query("select count(t) from Trip t where t.bus.id = :busId and t.status <> :excluded " +
               "and t.departureTime < :end and t.arrivalTime > :start")
        long countBusOverlaps(@Param("busId") Long busId, @Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end, @Param("excluded") TripStatus excluded);

        @Query("select count(t) from Trip t where t.driver.id = :driverId and t.status <> :excluded " +
               "and t.id <> :ignoreTripId and t.departureTime < :end and t.arrivalTime > :start")
        long countDriverOverlaps(@Param("driverId") Long driverId, @Param("start") LocalDateTime start,
                                 @Param("end") LocalDateTime end, @Param("excluded") TripStatus excluded,
                                 @Param("ignoreTripId") Long ignoreTripId);
    }

    public interface TripSeats extends JpaRepository<TripSeat, Long> {
        List<TripSeat> findByTripId(Long tripId);
        List<TripSeat> findByBookingId(Long bookingId);
    }

    public interface Bookings extends JpaRepository<Booking, Long> {
        Optional<Booking> findByPnr(String pnr);
        List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);
        List<Booking> findTop200ByOrderByCreatedAtDesc();
        List<Booking> findByTripId(Long tripId);
        long countByUserIdAndStatusAndExpiresAtAfter(Long userId, BookingStatus status, LocalDateTime now);
        long countByStatus(BookingStatus status);

        /** Scalar reads, so no entity is cached before the trip lock is taken. */
        @Query("select b.trip.id from Booking b where b.id = :id")
        Optional<Long> tripIdOf(@Param("id") Long id);

        @Query("select b.trip.id from Booking b where b.pnr = :pnr")
        Optional<Long> tripIdOfPnr(@Param("pnr") String pnr);

        @Query("select b.id from Booking b where b.status = :status and b.expiresAt < :now")
        List<Long> idsExpired(@Param("status") BookingStatus status, @Param("now") LocalDateTime now);

        @Transactional
        @Modifying
        @Query("update Booking b set b.whatsappStatus = :status where b.id = :id")
        void updateWhatsappStatus(@Param("id") Long id, @Param("status") WhatsAppStatus status);
    }

    public interface Payments extends JpaRepository<Payment, Long> {
        Optional<Payment> findByOrderId(String orderId);
        List<Payment> findByBookingId(Long bookingId);

        @Query("select p.booking.id from Payment p where p.orderId = :orderId")
        Optional<Long> bookingIdOfOrder(@Param("orderId") String orderId);

        @Query("select coalesce(sum(p.amount), 0) from Payment p where p.status <> :excluded")
        BigDecimal sumAmountExcluding(@Param("excluded") PaymentStatus excluded);
    }

    public interface Refunds extends JpaRepository<Refund, Long> {
        List<Refund> findAllByOrderByCreatedAtDesc();
        List<Refund> findByPaymentBookingId(Long bookingId);
        long countByStatus(RefundStatus status);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("select r from Refund r where r.id = :id")
        Optional<Refund> lockById(@Param("id") Long id);

        @Query("select coalesce(sum(r.amount), 0) from Refund r where r.status = :status")
        BigDecimal sumAmountByStatus(@Param("status") RefundStatus status);
    }
}
