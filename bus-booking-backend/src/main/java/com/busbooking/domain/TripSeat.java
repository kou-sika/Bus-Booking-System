package com.busbooking.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Availability of one seat on one trip. Changed only while the parent trip row is locked. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"trip_id", "seat_id"}))
public class TripSeat {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "trip_id") private Trip trip;
    @ManyToOne(optional = false, fetch = FetchType.LAZY) @JoinColumn(name = "seat_id") private Seat seat;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal fare;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private Enums.SeatStatus status = Enums.SeatStatus.AVAILABLE;
    private LocalDateTime holdUntil;
    private Long bookingId;

    public TripSeat() {}
    public TripSeat(Trip trip, Seat seat, BigDecimal fare) { this.trip = trip; this.seat = seat; this.fare = fare; }

    public Long getId() { return id; }
    public Trip getTrip() { return trip; }
    public Seat getSeat() { return seat; }
    public BigDecimal getFare() { return fare; }
    public Long getBookingId() { return bookingId; }

    /** An expired hold counts as available even before the cleanup job runs. */
    public Enums.SeatStatus effectiveStatus(LocalDateTime now) {
        if (status == Enums.SeatStatus.HELD && holdUntil.isBefore(now)) return Enums.SeatStatus.AVAILABLE;
        return status;
    }
    public void hold(Long bookingId, LocalDateTime until) {
        this.status = Enums.SeatStatus.HELD; this.bookingId = bookingId; this.holdUntil = until;
    }
    public void book(Long bookingId) {
        this.status = Enums.SeatStatus.BOOKED; this.bookingId = bookingId; this.holdUntil = null;
    }
    public void release() {
        this.status = Enums.SeatStatus.AVAILABLE; this.bookingId = null; this.holdUntil = null;
    }
}
