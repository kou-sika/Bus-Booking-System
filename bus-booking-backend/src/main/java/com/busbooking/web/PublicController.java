package com.busbooking.web;

import com.busbooking.dto.Dtos.*;
import com.busbooking.service.AuthService;
import com.busbooking.service.FleetService;
import com.busbooking.service.SeatStreamService;
import com.busbooking.service.TripService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;
import java.util.List;

/** Authentication plus the endpoints anyone can browse. */
@RestController
@RequestMapping("/api")
public class PublicController {
    private final AuthService auth;
    private final FleetService fleet;
    private final TripService trips;
    private final SeatStreamService stream;

    public PublicController(AuthService auth, FleetService fleet, TripService trips, SeatStreamService stream) {
        this.auth = auth;
        this.fleet = fleet;
        this.trips = trips;
        this.stream = stream;
    }

    @PostMapping("/auth/register")
    AuthResponse register(@Valid @RequestBody Register body) { return auth.register(body); }

    @PostMapping("/auth/login")
    AuthResponse login(@Valid @RequestBody Login body) { return auth.login(body); }

    @GetMapping("/auth/me")
    UserView me(@AuthenticationPrincipal Long userId) { return auth.me(userId); }

    @GetMapping("/routes")
    List<RouteView> routes() { return fleet.activeRoutes(); }

    @GetMapping("/trips/search")
    List<TripView> search(@RequestParam String source, @RequestParam String destination,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return trips.search(source, destination, date);
    }

    @GetMapping("/trips/{id}")
    TripDetail trip(@PathVariable Long id) { return trips.detail(id); }

    @GetMapping("/trips/{id}/stream")
    SseEmitter stream(@PathVariable Long id) { return stream.subscribe(id); }
}
