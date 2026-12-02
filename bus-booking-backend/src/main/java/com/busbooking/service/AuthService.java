package com.busbooking.service;

import com.busbooking.config.ApiException;
import com.busbooking.config.TokenService;
import com.busbooking.domain.Enums.Role;
import com.busbooking.domain.User;
import com.busbooking.dto.Dtos.*;
import com.busbooking.repo.Repositories.Users;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {
    private final Users users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;

    public AuthService(Users users, PasswordEncoder encoder, TokenService tokens) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
    }

    public User create(Register r, Role role) {
        String email = r.email().trim().toLowerCase();
        if (users.findByEmailIgnoreCase(email).isPresent()) throw ApiException.conflict("Email already registered");
        return users.save(new User(r.name().trim(), email, r.phone(), encoder.encode(r.password()), role));
    }

    public AuthResponse register(Register r) {
        return respond(create(r, Role.CUSTOMER));
    }

    public AuthResponse login(Login r) {
        User user = users.findByEmailIgnoreCase(r.email().trim())
                .filter(u -> encoder.matches(r.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
        return respond(user);
    }

    public UserView me(Long id) {
        return users.findById(id).map(UserView::of).orElseThrow(() -> ApiException.notFound("User"));
    }

    private AuthResponse respond(User user) {
        return new AuthResponse(tokens.issue(user.getId()), UserView.of(user));
    }
}
