package com.busbooking.config;

import com.busbooking.domain.Enums.*;
import com.busbooking.dto.Dtos.*;
import com.busbooking.service.FleetService;
import com.busbooking.service.TripService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Demo data that stays fresh: on every start (when app.seed=true) each demo route
 * gets a trip for every one of the next 30 days. Existing data is never changed.
 */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.seed", havingValue = "true")
public class DemoTripTopUp implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DemoTripTopUp.class);
    private static final int DAYS = 30;

    private record Demo(String source, String destination, int km, int minutes, int fare,
                        String boarding, String dropping) {}

    private static final Demo[] ROUTES = {
            new Demo("Hyderabad", "Bengaluru", 570, 540, 1200, "Ameerpet", "Majestic"),
            new Demo("Bengaluru", "Chennai", 350, 390, 700, "Silk Board", "Koyambedu"),
            new Demo("Mumbai", "Pune", 150, 210, 450, "Dadar", "Swargate"),
            new Demo("Chennai", "Bengaluru", 350, 390, 700, "Koyambedu", "Majestic"),
            new Demo("Coimbatore", "Chennai", 505, 510, 850, "Gandhipuram", "Koyambedu"),
            new Demo("Bengaluru", "Hyderabad", 570, 540, 1200, "Majestic", "Ameerpet"),
            new Demo("Madurai", "Coimbatore", 215, 270, 400, "Mattuthavani", "Gandhipuram"),
    };

    private final FleetService fleet;
    private final TripService trips;
    private final Clock clock;

    public DemoTripTopUp(FleetService fleet, TripService trips, Clock clock) {
        this.fleet = fleet;
        this.trips = trips;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {
        LocalDate today = LocalDate.now(clock);
        int added = 0;
        for (int i = 0; i < ROUTES.length; i++) {
            Demo demo = ROUTES[i];
            RouteView route = route(demo);
            if (!route.active()) continue;
            Long busId = null;
            Long driverId = null;
            for (int day = 1; day <= DAYS; day++) {
                LocalDate date = today.plusDays(day);
                if (!trips.search(demo.source(), demo.destination(), date).isEmpty()) continue;
                if (busId == null) {
                    busId = bus(i);
                    driverId = driver(i, today);
                }
                try {
                    trips.schedule(new TripRequest(route.id(), busId, driverId,
                            date.atTime(21, 0), BigDecimal.valueOf(demo.fare())));
                    added++;
                } catch (ApiException e) {
                    log.warn("No demo trip for {} to {} on {}: {}",
                            demo.source(), demo.destination(), date, e.getMessage());
                }
            }
        }
        log.info("Demo trips added: {}", added);
    }

    private RouteView route(Demo demo) {
        return fleet.allRoutes().stream()
                .filter(r -> r.source().equalsIgnoreCase(demo.source())
                        && r.destination().equalsIgnoreCase(demo.destination()))
                // Prefer an active route if the same pair was entered more than once.
                .sorted((a, b) -> Boolean.compare(b.active(), a.active()))
                .findFirst()
                .orElseGet(() -> {
                    RouteView created = fleet.saveRoute(null, new RouteRequest(
                            demo.source(), demo.destination(), demo.km(), demo.minutes(), true));
                    fleet.savePoint(created.id(), null, new PointRequest(
                            demo.boarding(), demo.source(), PointType.BOARDING, 0, true));
                    fleet.savePoint(created.id(), null, new PointRequest(
                            demo.dropping(), demo.destination(), PointType.DROPPING, demo.minutes(), true));
                    return created;
                });
    }

    private Long bus(int i) {
        String registration = "DEMO000" + i;
        return fleet.allBuses().stream()
                .filter(b -> b.registrationNo().equals(registration))
                .map(BusView::id)
                .findFirst()
                .orElseGet(() -> fleet.saveBus(null, new BusRequest(registration, "BusGo Express " + (i + 1),
                        true, LayoutType.SEATER_2X2, 10, true)).id());
    }

    private Long driver(int i, LocalDate today) {
        String licence = "DEMO-DL-00" + i;
        return fleet.allDrivers().stream()
                .filter(d -> d.licenseNo().equals(licence))
                .map(DriverView::id)
                .findFirst()
                .orElseGet(() -> fleet.saveDriver(null, new DriverRequest("Demo Driver " + (i + 1),
                        "970000000" + i, licence, today.plusYears(3), DriverStatus.ACTIVE)).id());
    }
}
