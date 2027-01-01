package com.fashionchain.controller.api;

import com.fashionchain.dto.LoginRequest;
import com.fashionchain.dto.RefreshRequest;
import com.fashionchain.dto.RegisterRequest;
import com.fashionchain.dto.TokenResponse;
import com.fashionchain.entity.User;
import com.fashionchain.security.AppUserDetails;
import com.fashionchain.security.JwtService;
import com.fashionchain.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** API cho client ngoài (Postman, mobile): token trả trong body, gửi lại qua header Bearer. */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private final AuthService authService;
    private final JwtService jwtService;

    public AuthApiController(AuthService authService, JwtService jwtService) {
        this.authService = authService;
        this.jwtService = jwtService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> register(@Valid @RequestBody RegisterRequest req) {
        User u = authService.register(req);
        return Map.of("id", u.getId(), "email", u.getEmail());
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest req) {
        return TokenResponse.of(authService.login(req), jwtService.getAccessTtl().toSeconds());
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest req) {
        return TokenResponse.of(authService.refresh(req.refreshToken()), jwtService.getAccessTtl().toSeconds());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest req) {
        authService.logout(req.refreshToken());
    }

    @GetMapping("/me")
    public AppUserDetails me(@AuthenticationPrincipal AppUserDetails user) {
        return user;
    }
}
