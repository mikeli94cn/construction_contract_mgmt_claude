package com.example.ccm.identity.application;

import com.example.ccm.identity.domain.AppUser;
import com.example.ccm.identity.domain.Role;
import com.example.ccm.identity.infrastructure.AppUserRepository;
import com.example.ccm.shared.security.SecurityProperties;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    public record Token(String accessToken, long expiresInSeconds) {}

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwtEncoder;
    private final SecurityProperties props;
    // Used to equalise timing when the username does not exist.
    private final String dummyHash;

    public AuthService(AppUserRepository users, PasswordEncoder encoder, JwtEncoder jwtEncoder, SecurityProperties props) {
        this.users = users;
        this.encoder = encoder;
        this.jwtEncoder = jwtEncoder;
        this.props = props;
        this.dummyHash = encoder.encode("dummy-password");
    }

    @Transactional(readOnly = true)
    public Token login(String username, String password) {
        AppUser user = users.findByUsername(username).orElse(null);
        boolean ok = encoder.matches(password, user != null ? user.getPasswordHash() : dummyHash);
        if (user == null || !ok || !user.isEnabled()) {
            throw new BadCredentialsException("Invalid credentials");
        }
        Duration ttl = Duration.ofMinutes(props.accessTokenMinutes());
        Instant now = Instant.now();
        List<String> roles = user.getRoles().stream().map(Role::getCode).sorted().toList();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .subject(String.valueOf(user.getId()))
            .claim("username", user.getUsername())
            .claim("roles", roles)
            .issuedAt(now)
            .expiresAt(now.plus(ttl))
            .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new Token(token, ttl.toSeconds());
    }
}
