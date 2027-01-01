package com.fashionchain.security;

import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey key;
    private final Duration accessTtl;

    public JwtService(@Value("${app.jwt.secret}") String secretBase64,
                      @Value("${app.jwt.access-ttl}") Duration accessTtl) {
        byte[] bytes = secretBase64 == null || secretBase64.isBlank() ? new byte[0] : Decoders.BASE64.decode(secretBase64);
        if (bytes.length < 32) {
            throw new IllegalStateException("app.jwt.secret phải là Base64 của ít nhất 32 byte (xem application-local.example.yml)");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.accessTtl = accessTtl;
    }

    public String generateAccessToken(User user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(user.getEmail())
                .claim("uid", user.getId())
                .claim("name", user.getFullName())
                .claim("role", user.getRole().name())
                .claim("branchId", user.getBranch() == null ? null : user.getBranch().getId())
                .claim("regionId", user.getRegion() == null ? null : user.getRegion().getId())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + accessTtl.toMillis()))
                .signWith(key)
                .compact();
    }

    /** @throws io.jsonwebtoken.JwtException nếu token sai chữ ký, hỏng hoặc hết hạn. */
    public AppUserDetails parse(String token) {
        Claims c = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        return new AppUserDetails(
                c.get("uid", Long.class),
                c.getSubject(),
                c.get("name", String.class),
                Role.valueOf(c.get("role", String.class)),
                c.get("branchId", Long.class),
                c.get("regionId", Long.class));
    }

    public Duration getAccessTtl() {
        return accessTtl;
    }
}
