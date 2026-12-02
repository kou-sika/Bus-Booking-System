package com.busbooking.service;

import com.busbooking.config.ApiException;
import com.busbooking.domain.*;
import com.busbooking.dto.Dtos.*;
import com.busbooking.repo.Repositories.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Routes, boarding points, buses, seat layouts and drivers. */
@Service
@Transactional
public class FleetService {
    private final Routes routes;
    private final BoardingPoints points;
    private final Buses buses;
    private final Seats seats;
    private final Drivers drivers;
    private final Trips trips;

    public FleetService(Routes routes, BoardingPoints points, Buses buses, Seats seats, Drivers drivers, Trips trips) {
        this.routes = routes;
        this.points = points;
        this.buses = buses;
        this.seats = seats;
        this.drivers = drivers;
        this.trips = trips;
    }

    // ---------- routes ----------
    public List<RouteView> activeRoutes() {
        return routes.findByActiveTrueOrderBySourceAscDestinationAsc().stream().map(RouteView::of).toList();
    }

    public List<RouteView> allRoutes() {
        return routes.findAll().stream().map(RouteView::of).toList();
    }

    public RouteView saveRoute(Long id, RouteRequest r) {
        if (r.source().trim().equalsIgnoreCase(r.destination().trim()))
            throw ApiException.bad("Source and destination must differ");
        Route route = id == null ? new Route() : route(id);
        route.update(r.source().trim(), r.destination().trim(), r.distanceKm(), r.durationMinutes(), r.active());
        return RouteView.of(routes.save(route));
    }

    // ---------- boarding / dropping points ----------
    public List<PointView> points(Long routeId) {
        return points.findByRouteIdOrderByOffsetMinutes(routeId).stream().map(PointView::of).toList();
    }

    public PointView savePoint(Long routeId, Long id, PointRequest r) {
        Route route = route(routeId);
        if (r.offsetMinutes() > route.getDurationMinutes())
            throw ApiException.bad("Offset cannot exceed the route duration");
        BoardingPoint point = id == null ? new BoardingPoint()
                : points.findById(id).filter(p -> p.getRoute().getId().equals(routeId))
                        .orElseThrow(() -> ApiException.notFound("Boarding point"));
        point.update(route, r.name().trim(), r.address(), r.type(), r.offsetMinutes(), r.active());
        return PointView.of(points.save(point));
    }

    // ---------- buses and seat layout ----------
    public List<BusView> allBuses() {
        return buses.findAll().stream().map(BusView::of).toList();
    }

    public BusView saveBus(Long id, BusRequest r) {
        Bus bus = id == null ? new Bus() : bus(id);
        boolean layoutChanged = id == null || bus.getLayoutType() != r.layoutType() || bus.getSeatRows() != r.seatRows();
        if (id != null && layoutChanged && trips.existsByBusId(id))
            throw ApiException.conflict("Layout cannot change once trips exist for this bus. Add a new bus instead.");
        bus.update(r.registrationNo().trim().toUpperCase(), r.name().trim(), r.airConditioned(), r.active());
        bus.setLayout(r.layoutType(), r.seatRows());
        bus = buses.save(bus);
        if (layoutChanged) {
            seats.deleteByBusId(bus.getId());
            seats.flush();
            seats.saveAll(LayoutGenerator.generate(bus));
        }
        return BusView.of(bus);
    }

    public List<SeatView> seats(Long busId) {
        return seats.findByBusIdOrderByDeckAscRowNoAscColNoAsc(busId).stream().map(SeatView::of).toList();
    }

    /** Applies to trips scheduled after the change; existing trips keep their seats and fares. */
    public SeatView configureSeat(Long seatId, SeatRequest r) {
        Seat seat = seats.findById(seatId).orElseThrow(() -> ApiException.notFound("Seat"));
        seat.configure(r.ladiesOnly(), r.surcharge(), r.active());
        return SeatView.of(seat);
    }

    // ---------- drivers ----------
    public List<DriverView> allDrivers() {
        return drivers.findAll().stream().map(DriverView::of).toList();
    }

    public DriverView saveDriver(Long id, DriverRequest r) {
        Driver driver = id == null ? new Driver() : driver(id);
        driver.update(r.name().trim(), r.phone(), r.licenseNo().trim().toUpperCase(), r.licenseExpiry(), r.status());
        return DriverView.of(drivers.save(driver));
    }

    Route route(Long id) { return routes.findById(id).orElseThrow(() -> ApiException.notFound("Route")); }
    Bus bus(Long id) { return buses.findById(id).orElseThrow(() -> ApiException.notFound("Bus")); }
    Driver driver(Long id) { return drivers.findById(id).orElseThrow(() -> ApiException.notFound("Driver")); }
}
