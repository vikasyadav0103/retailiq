package com.innov8labs.retailiq.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthApiController {

    private final AuthService service;

    public AuthApiController(AuthService s) {
        service = s;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthService.AuthResponse> register(@Valid @RequestBody RegisterRequest r) {
        AuthService.AuthResponse body = service.register(
                new AuthService.RegisterRequest(r.businessName(), r.ownerName(), r.email(), r.password(), r.currencyCode()));
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthService.AuthResponse> login(@Valid @RequestBody LoginRequest r) {
        return ResponseEntity.ok(service.login(new AuthService.LoginRequest(r.email(), r.password())));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthService.AuthResponse> refresh(@Valid @RequestBody RefreshRequest r) {
        return ResponseEntity.ok(service.refresh(r.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) RefreshRequest r) {
        service.logout(r != null ? r.refreshToken() : null);
        return ResponseEntity.noContent().build();
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 160) String businessName,
            @NotBlank @Size(max = 120) String ownerName,
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(min = 12, max = 72) String password,
            @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currencyCode) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {}

    public record RefreshRequest(
            @NotBlank String refreshToken) {}
}
