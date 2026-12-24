package org.sih.healthcare.service;

import java.util.Locale;
import org.sih.healthcare.dto.AuthenticationResponse;
import org.sih.healthcare.dto.CurrentUserResponse;
import org.sih.healthcare.dto.LoginRequest;
import org.sih.healthcare.dto.RegisterRequest;
import org.sih.healthcare.entity.Role;
import org.sih.healthcare.entity.User;
import org.sih.healthcare.exception.UnauthorizedException;
import org.sih.healthcare.repository.UserRepository;
import org.sih.healthcare.security.AuthenticatedUser;
import org.sih.healthcare.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    public AuthenticationService(UserRepository users, PasswordEncoder passwordEncoder,
                                 AuthenticationManager authenticationManager, JwtService jwtService) {
        this.users = users; this.passwordEncoder = passwordEncoder; this.authenticationManager = authenticationManager; this.jwtService = jwtService;
    }
    @Transactional
    public AuthenticationResponse register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) throw new IllegalArgumentException("ADMIN accounts cannot be created through public registration");
        String email = normaliseEmail(request.email());
        if (users.existsByUsernameIgnoreCase(email)) throw new IllegalArgumentException("An account with this email already exists");
        User user = new User(); user.setDisplayName(request.name().trim()); user.setUsername(email);
        user.setPasswordHash(passwordEncoder.encode(request.password())); user.setRole(request.role()); user.setActive(true);
        return response(users.save(user));
    }
    @Transactional(readOnly = true)
    public AuthenticationResponse login(LoginRequest request) {
        String email = normaliseEmail(request.email());
        try {
            var authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
            return responseFromPrincipal((AuthenticatedUser) authentication.getPrincipal());
        } catch (AuthenticationException ex) { throw new UnauthorizedException("Invalid email or password"); }
    }
    @Transactional(readOnly = true)
    public CurrentUserResponse currentUser(AuthenticatedUser principal) { return current(principal); }
    private AuthenticationResponse response(User user) { return responseFromPrincipal(AuthenticatedUser.from(user)); }
    private AuthenticationResponse responseFromPrincipal(AuthenticatedUser principal) {
        return new AuthenticationResponse(jwtService.generateToken(principal), "Bearer", jwtService.expirationSeconds(), current(principal));
    }
    private CurrentUserResponse current(AuthenticatedUser principal) {
        User user = users.findById(principal.id()).orElseThrow(() -> new UnauthorizedException("User account no longer exists"));
        return new CurrentUserResponse(user.getId(), user.getDisplayName(), user.getUsername(), user.getRole(), user.isActive(), user.getCreatedAt());
    }
    private String normaliseEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
}
