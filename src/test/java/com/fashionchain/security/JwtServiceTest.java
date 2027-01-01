package com.fashionchain.security;

import com.fashionchain.entity.StoreBranch;
import com.fashionchain.entity.User;
import com.fashionchain.entity.enums.Role;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

public class JwtServiceTest {

    public static final String SECRET = "dGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtdGVzdC1zZWNyZXQtMTIzNDU2Nzg5MA==";

    static User staff() {
        StoreBranch branch = new StoreBranch();
        branch.setId(3L);
        User u = new User();
        u.setId(6L);
        u.setEmail("staff.hcm@fashion.vn");
        u.setFullName("Võ Quốc Bảo");
        u.setRole(Role.STAFF);
        u.setBranch(branch);
        return u;
    }

    @Test
    void generate_thenParse_returnsPrincipal() {
        JwtService jwt = new JwtService(SECRET, Duration.ofMinutes(15));
        AppUserDetails p = jwt.parse(jwt.generateAccessToken(staff()));
        assertThat(p).isEqualTo(new AppUserDetails(6L, "staff.hcm@fashion.vn", "Võ Quốc Bảo", Role.STAFF, 3L));
    }

    @Test
    void customerWithoutBranch_parsesNullBranch() {
        User u = staff();
        u.setRole(Role.CUSTOMER);
        u.setBranch(null);
        JwtService jwt = new JwtService(SECRET, Duration.ofMinutes(15));
        assertThat(jwt.parse(jwt.generateAccessToken(u)).branchId()).isNull();
    }

    @Test
    void expiredToken_throws() {
        JwtService jwt = new JwtService(SECRET, Duration.ofSeconds(-5));
        String token = jwt.generateAccessToken(staff());
        assertThatThrownBy(() -> jwt.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void tamperedToken_throws() {
        JwtService jwt = new JwtService(SECRET, Duration.ofMinutes(15));
        String token = jwt.generateAccessToken(staff());
        String tampered = token.substring(0, token.length() - 3) + (token.endsWith("AAA") ? "BBB" : "AAA");
        assertThatThrownBy(() -> jwt.parse(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenFromOtherSecret_throws() {
        String other = "b3RoZXItc2VjcmV0LW90aGVyLXNlY3JldC1vdGhlci1zZWNyZXQtMTIzNDU2Nzg=";
        String token = new JwtService(other, Duration.ofMinutes(15)).generateAccessToken(staff());
        assertThatThrownBy(() -> new JwtService(SECRET, Duration.ofMinutes(15)).parse(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void missingOrShortSecret_failsFast() {
        assertThatThrownBy(() -> new JwtService("", Duration.ofMinutes(15)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new JwtService("c2hvcnQ=", Duration.ofMinutes(15)))
                .isInstanceOf(IllegalStateException.class);
    }
}
