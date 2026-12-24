package org.sih.healthcare.controller;

import jakarta.validation.Valid;
import org.sih.healthcare.dto.AuthenticationResponse;
import org.sih.healthcare.dto.CurrentUserResponse;
import org.sih.healthcare.dto.LoginRequest;
import org.sih.healthcare.dto.RegisterRequest;
import org.sih.healthcare.security.AuthenticatedUser;
import org.sih.healthcare.service.AuthenticationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationService authenticationService;
    public AuthController(AuthenticationService authenticationService) { this.authenticationService = authenticationService; }
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public AuthenticationResponse register(@Valid @RequestBody RegisterRequest request) { return authenticationService.register(request); }
    @PostMapping("/login")
    public AuthenticationResponse login(@Valid @RequestBody LoginRequest request) { return authenticationService.login(request); }
    @GetMapping("/me")
    public CurrentUserResponse me(Authentication authentication) {
        return authenticationService.currentUser((AuthenticatedUser) authentication.getPrincipal());
    }
}
