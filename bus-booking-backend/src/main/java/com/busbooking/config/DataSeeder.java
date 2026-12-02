package com.busbooking.config;

import com.busbooking.domain.Enums.*;
import com.busbooking.dto.Dtos.*;
import com.busbooking.repo.Repositories.Users;
import com.busbooking.service.AuthService;
import com.busbooking.service.FleetService;
import com.busbooking.service.TripService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

/** Demo data, inserted once into an empty database when app.seed=true. */
@Component
@org.springframework.core.annotation.Order(1)
@ConditionalOnProperty(name = "app.seed", havingValue = "true")
public class DataSeeder implements CommandLineRunner {
    private final Users users;
    private final AuthService auth;
    private final FleetService fleet;
    private final TripService trips;
    private final Clock clock;
    private final String password;

    public DataSeeder(Users users, AuthService auth, FleetService fleet, TripService trips, Clock clock,
                      @Value("${app.seed-password}") String password) {
        this.users = users;
        this.auth = auth;
        this.fleet = fleet;
        this.trips = trips;
        this.clock = clock;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) return;
        auth.create(new Register("Admin", "admin@bus.com", "9000000001", password), Role.ADMIN);
        auth.create(new Register("Conductor", "conductor@bus.com", "9000000002", password), Role.CONDUCTOR);
        auth.create(new Register("Demo Customer", "user@bus.com", "9000000003", password), Role.CUSTOMER);

        String[][] pairs = {{"Hyderabad", "Bengaluru"}, {"Bengaluru", "Chennai"}, {"Mumbai", "Pune"}};
        int[][] sizes = {{570, 540}, {350, 390}, {150, 210}};
        String[][] stops = {{"Ameerpet", "Majestic"}, {"Silk Board", "Koyambedu"}, {"Dadar", "Swargate"}};
        LayoutType[] layouts = {LayoutType.SLEEPER_2X1, LayoutType.SEATER_2X2, LayoutType.SEATER_2X3};
        int[] fares = {1200, 700, 450};
        LocalDate today = LocalDate.now(clock);

        for (int i = 0; i < pairs.length; i++) {
            RouteView route = fleet.saveRoute(null,
                    new RouteRequest(pairs[i][0], pairs[i][1], sizes[i][0], sizes[i][1], true));
            fleet.savePoint(route.id(), null, new PointRequest(stops[i][0], pairs[i][0], PointType.BOARDING, 0, true));
            fleet.savePoint(route.id(), null,
                    new PointRequest(pairs[i][0] + " Bypass", pairs[i][0], PointType.BOARDING, 30, true));
            fleet.savePoint(route.id(), null,
                    new PointRequest(stops[i][1], pairs[i][1], PointType.DROPPING, sizes[i][1], true));

            BusView bus = fleet.saveBus(null, new BusRequest("TS09AB100" + i, "Express " + (i + 1), i != 2,
                    layouts[i], i == 0 ? 6 : 10, true));
            DriverView driver = fleet.saveDriver(null, new DriverRequest("Driver " + (i + 1), "980000000" + i,
                    "DL-2020-00" + i, today.plusYears(3), DriverStatus.ACTIVE));
            for (int day = 1; day <= 7; day++) {
                trips.schedule(new TripRequest(route.id(), bus.id(), driver.id(),
                        today.plusDays(day).atTime(20 + i, 0), BigDecimal.valueOf(fares[i])));
            }
        }
    }
}
