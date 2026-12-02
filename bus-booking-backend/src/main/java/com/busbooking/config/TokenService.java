package com.busbooking.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.Optional;

/** Compact signed login token: userId.expiryEpochSeconds.signature */
@Component
public class TokenService {
    private final String secret;
    private final long hours;
    private final Clock clock;

    public TokenService(@Value("${app.secret}") String secret, @Value("${app.token-hours}") long hours, Clock clock) {
        if (secret.length() < 32) throw new IllegalStateException("app.secret must be at least 32 characters");
        this.secret = secret;
        this.hours = hours;
        this.clock = clock;
    }

    public String issue(Long userId) {
        String payload = userId + "." + (clock.instant().getEpochSecond() + hours * 3600);
        return payload + "." + Hmac.hex(secret, "auth:" + payload);
    }

    public Optional<Long> verify(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) return Optional.empty();
        if (!Hmac.matches(Hmac.hex(secret, "auth:" + parts[0] + "." + parts[1]), parts[2])) return Optional.empty();
        if (Long.parseLong(parts[1]) < clock.instant().getEpochSecond()) return Optional.empty();
        return Optional.of(Long.parseLong(parts[0]));
    }
}
