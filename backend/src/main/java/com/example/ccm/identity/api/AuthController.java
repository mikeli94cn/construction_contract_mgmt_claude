package com.example.ccm.identity.api;

import com.example.ccm.identity.application.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}
    public record LoginResponse(String accessToken, String tokenType, long expiresIn) {}
    public record MeResponse(Long id, String username, List<String> roles) {}

    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/login")
    LoginResponse login(@Valid @RequestBody LoginRequest req) {
        AuthService.Token t = auth.login(req.username(), req.password());
        return new LoginResponse(t.accessToken(), "Bearer", t.expiresInSeconds());
    }

    @GetMapping("/me")
    MeResponse me(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();
        return new MeResponse(Long.valueOf(jwt.getSubject()), jwt.getClaimAsString("username"), jwt.getClaimAsStringList("roles"));
    }
}
