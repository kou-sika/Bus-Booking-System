package com.busbooking.web;

import com.busbooking.domain.Enums.BookingStatus;
import com.busbooking.domain.Enums.PaymentStatus;
import com.busbooking.domain.Enums.RefundStatus;
import com.busbooking.dto.Dtos.*;
import com.busbooking.repo.Repositories.*;
import com.busbooking.service.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final FleetService fleet;
    private final TripService trips;
    private final BookingService bookingService;
    private final RefundService refundService;
    private final AuthService auth;
    private final Routes routes;
    private final Buses buses;
    private final Drivers drivers;
    private final Bookings bookings;
    private final Payments payments;
    private final Refunds refunds;

    public AdminController(FleetService fleet, TripService trips, BookingService bookingService,
                           RefundService refundService, AuthService auth, Routes routes, Buses buses,
                           Drivers drivers, Bookings bookings, Payments payments, Refunds refunds) {
        this.fleet = fleet;
        this.trips = trips;
        this.bookingService = bookingService;
        this.refundService = refundService;
        this.auth = auth;
        this.routes = routes;
        this.buses = buses;
        this.drivers = drivers;
        this.bookings = bookings;
        this.payments = payments;
        this.refunds = refunds;
    }

    @GetMapping("/dashboard")
    Dashboard dashboard() {
        return new Dashboard(routes.count(), buses.count(), drivers.count(),
                bookings.countByStatus(BookingStatus.CONFIRMED),
                refunds.countByStatus(RefundStatus.REQUESTED),
                payments.sumAmountExcluding(PaymentStatus.CREATED)
                        .subtract(refunds.sumAmountByStatus(RefundStatus.PROCESSED)));
    }

    @PostMapping("/staff")
    UserView staff(@Valid @RequestBody StaffRequest body) {
        return UserView.of(auth.create(body.account(), body.role()));
    }

    @GetMapping("/routes")
    List<RouteView> routes() { return fleet.allRoutes(); }
    @PostMapping("/routes")
    RouteView addRoute(@Valid @RequestBody RouteRequest body) { return fleet.saveRoute(null, body); }
    @PutMapping("/routes/{id}")
    RouteView editRoute(@PathVariable Long id, @Valid @RequestBody RouteRequest body) { return fleet.saveRoute(id, body); }

    @GetMapping("/routes/{routeId}/points")
    List<PointView> points(@PathVariable Long routeId) { return fleet.points(routeId); }
    @PostMapping("/routes/{routeId}/points")
    PointView addPoint(@PathVariable Long routeId, @Valid @RequestBody PointRequest body) {
        return fleet.savePoint(routeId, null, body);
    }
    @PutMapping("/routes/{routeId}/points/{id}")
    PointView editPoint(@PathVariable Long routeId, @PathVariable Long id, @Valid @RequestBody PointRequest body) {
        return fleet.savePoint(routeId, id, body);
    }

    @GetMapping("/buses")
    List<BusView> buses() { return fleet.allBuses(); }
    @PostMapping("/buses")
    BusView addBus(@Valid @RequestBody BusRequest body) { return fleet.saveBus(null, body); }
    @PutMapping("/buses/{id}")
    BusView editBus(@PathVariable Long id, @Valid @RequestBody BusRequest body) { return fleet.saveBus(id, body); }
    @GetMapping("/buses/{id}/seats")
    List<SeatView> seats(@PathVariable Long id) { return fleet.seats(id); }
    @PutMapping("/seats/{id}")
    SeatView editSeat(@PathVariable Long id, @Valid @RequestBody SeatRequest body) { return fleet.configureSeat(id, body); }

    @GetMapping("/drivers")
    List<DriverView> drivers() { return fleet.allDrivers(); }
    @PostMapping("/drivers")
    DriverView addDriver(@Valid @RequestBody DriverRequest body) { return fleet.saveDriver(null, body); }
    @PutMapping("/drivers/{id}")
    DriverView editDriver(@PathVariable Long id, @Valid @RequestBody DriverRequest body) {
        return fleet.saveDriver(id, body);
    }

    @GetMapping("/trips")
    List<AdminTripView> trips() { return trips.upcoming(); }
    @PostMapping("/trips")
    AdminTripView schedule(@Valid @RequestBody TripRequest body) { return trips.schedule(body); }
    @PutMapping("/trips/{id}/driver")
    AdminTripView assign(@PathVariable Long id, @Valid @RequestBody DriverAssign body) {
        return trips.assignDriver(id, body.driverId());
    }
    @PostMapping("/trips/{id}/cancel")
    AdminTripView cancel(@PathVariable Long id) { return trips.cancel(id); }
    @PostMapping("/trips/{id}/complete")
    AdminTripView complete(@PathVariable Long id) { return trips.complete(id); }

    @GetMapping("/bookings")
    List<BookingView> bookings() { return bookingService.recent(); }

    @GetMapping("/refunds")
    List<RefundView> refunds() { return refundService.all(); }
    @PostMapping("/refunds/{id}/approve")
    RefundView approve(@PathVariable Long id) { return refundService.approve(id); }
    @PostMapping("/refunds/{id}/reject")
    RefundView reject(@PathVariable Long id) { return refundService.reject(id); }
}
