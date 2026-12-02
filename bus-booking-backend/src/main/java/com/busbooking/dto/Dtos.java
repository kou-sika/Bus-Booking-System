package com.busbooking.dto;

import com.busbooking.domain.*;
import com.busbooking.domain.Enums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Request and response bodies. Entities are never serialised directly. */
public final class Dtos {
    private Dtos() {}

    // ---------- requests ----------
    public record Register(@NotBlank String name, @NotBlank @Email String email,
                           @NotBlank @Pattern(regexp = "\\+?[0-9]{10,15}") String phone,
                           @NotBlank @Size(min = 8, max = 72) String password) {}
    public record Login(@NotBlank String email, @NotBlank String password) {}
    public record StaffRequest(@Valid @NotNull Register account, @NotNull Role role) {}

    public record RouteRequest(@NotBlank String source, @NotBlank String destination,
                               @Positive int distanceKm, @Positive int durationMinutes, boolean active) {}
    public record PointRequest(@NotBlank String name, String address, @NotNull PointType type,
                               @PositiveOrZero int offsetMinutes, boolean active) {}
    public record BusRequest(@NotBlank String registrationNo, @NotBlank String name, boolean airConditioned,
                             @NotNull LayoutType layoutType, @Min(1) @Max(20) int seatRows, boolean active) {}
    public record SeatRequest(boolean ladiesOnly, @NotNull @PositiveOrZero BigDecimal surcharge, boolean active) {}
    public record DriverRequest(@NotBlank String name, @NotBlank String phone, @NotBlank String licenseNo,
                                @NotNull LocalDate licenseExpiry, @NotNull DriverStatus status) {}
    public record TripRequest(@NotNull Long routeId, @NotNull Long busId, @NotNull Long driverId,
                              @NotNull LocalDateTime departureTime, @NotNull @Positive BigDecimal baseFare) {}
    public record DriverAssign(@NotNull Long driverId) {}

    public record PassengerRequest(@NotNull Long tripSeatId, @NotBlank String name,
                                   @Min(1) @Max(120) int age, @NotNull Gender gender) {}
    public record BookingRequest(@NotNull Long tripId, @NotNull Long boardingPointId, @NotNull Long droppingPointId,
                                 @NotBlank @Pattern(regexp = "\\+?[0-9]{10,15}") String contactPhone,
                                 @NotEmpty List<@Valid PassengerRequest> passengers) {}
    public record CancelRequest(String reason) {}
    public record OrderRequest(@NotNull Long bookingId) {}
    public record VerifyPayment(@NotBlank String orderId, @NotBlank String paymentId, String signature) {}
    public record TicketToken(@NotBlank String token) {}

    // ---------- responses ----------
    public record UserView(Long id, String name, String email, String phone, Role role) {
        public static UserView of(User u) {
            return new UserView(u.getId(), u.getName(), u.getEmail(), u.getPhone(), u.getRole());
        }
    }
    public record AuthResponse(String token, UserView user) {}

    public record RouteView(Long id, String source, String destination, int distanceKm,
                            int durationMinutes, boolean active) {
        public static RouteView of(Route r) {
            return new RouteView(r.getId(), r.getSource(), r.getDestination(), r.getDistanceKm(),
                    r.getDurationMinutes(), r.isActive());
        }
    }
    public record PointView(Long id, String name, String address, PointType type, int offsetMinutes, boolean active) {
        public static PointView of(BoardingPoint p) {
            return new PointView(p.getId(), p.getName(), p.getAddress(), p.getType(), p.getOffsetMinutes(), p.isActive());
        }
    }
    public record BusView(Long id, String registrationNo, String name, boolean airConditioned,
                          LayoutType layoutType, int seatRows, boolean active) {
        public static BusView of(Bus b) {
            return new BusView(b.getId(), b.getRegistrationNo(), b.getName(), b.isAirConditioned(),
                    b.getLayoutType(), b.getSeatRows(), b.isActive());
        }
    }
    public record SeatView(Long id, String seatNumber, Deck deck, int rowNo, int colNo, boolean sleeper,
                           boolean ladiesOnly, BigDecimal surcharge, boolean active) {
        public static SeatView of(Seat s) {
            return new SeatView(s.getId(), s.getSeatNumber(), s.getDeck(), s.getRowNo(), s.getColNo(),
                    s.isSleeper(), s.isLadiesOnly(), s.getSurcharge(), s.isActive());
        }
    }
    public record DriverView(Long id, String name, String phone, String licenseNo,
                             LocalDate licenseExpiry, DriverStatus status) {
        public static DriverView of(Driver d) {
            return new DriverView(d.getId(), d.getName(), d.getPhone(), d.getLicenseNo(),
                    d.getLicenseExpiry(), d.getStatus());
        }
    }
    /** Public trip details: no driver information. */
    public record TripView(Long id, RouteView route, String busName, String registrationNo, boolean airConditioned,
                           LayoutType layoutType, LocalDateTime departureTime, LocalDateTime arrivalTime,
                           BigDecimal baseFare, TripStatus status, long availableSeats) {}
    public record AdminTripView(TripView trip, Long driverId, String driverName) {}
    public record TripSeatView(Long tripSeatId, String seatNumber, Deck deck, int rowNo, int colNo,
                               boolean sleeper, boolean ladiesOnly, BigDecimal fare, SeatStatus status) {}
    public record TripDetail(TripView trip, List<TripSeatView> seats, List<PointView> points) {}

    public record PassengerView(Long id, String seatNumber, String name, int age, Gender gender,
                                BigDecimal fare, LocalDateTime boardedAt) {
        public static PassengerView of(Passenger p) {
            return new PassengerView(p.getId(), p.getSeatNumber(), p.getName(), p.getAge(), p.getGender(),
                    p.getFare(), p.getBoardedAt());
        }
    }
    public record BookingView(Long id, String pnr, BookingStatus status, String source, String destination,
                              String busName, String registrationNo, LocalDateTime departureTime,
                              LocalDateTime boardingTime, String boardingPoint, String droppingPoint,
                              String contactPhone, BigDecimal totalAmount, LocalDateTime expiresAt,
                              WhatsAppStatus whatsappStatus, List<PassengerView> passengers) {
        public static BookingView of(Booking b) {
            Trip t = b.getTrip();
            return new BookingView(b.getId(), b.getPnr(), b.getStatus(), t.getRoute().getSource(),
                    t.getRoute().getDestination(), t.getBus().getName(), t.getBus().getRegistrationNo(),
                    t.getDepartureTime(),
                    t.getDepartureTime().plusMinutes(b.getBoardingPoint().getOffsetMinutes()),
                    b.getBoardingPoint().getName(), b.getDroppingPoint().getName(), b.getContactPhone(),
                    b.getTotalAmount(), b.getExpiresAt(), b.getWhatsappStatus(),
                    b.getPassengers().stream().map(PassengerView::of).toList());
        }
    }
    public record RefundQuote(BigDecimal paid, int refundPercent, BigDecimal refundAmount, BigDecimal deduction) {}
    public record RefundView(Long id, String pnr, BigDecimal amount, BigDecimal deduction, String reason,
                             RefundStatus status, String gatewayRefundId, String note,
                             LocalDateTime createdAt, LocalDateTime processedAt) {
        public static RefundView of(Refund r) {
            return new RefundView(r.getId(), r.getPayment().getBooking().getPnr(), r.getAmount(), r.getDeduction(),
                    r.getReason(), r.getStatus(), r.getGatewayRefundId(), r.getNote(),
                    r.getCreatedAt(), r.getProcessedAt());
        }
    }
    public record OrderResponse(String mode, String keyId, String orderId, long amountPaise, String currency) {}
    public record TicketCheck(boolean valid, String message, BookingView booking) {}
    public record Dashboard(long routes, long buses, long drivers, long confirmedBookings,
                            long pendingRefunds, BigDecimal netRevenue) {}
}
