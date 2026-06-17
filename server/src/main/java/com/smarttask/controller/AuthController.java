package com.smarttask.controller;

import com.smarttask.dto.*;
import com.smarttask.service.AuthService;
import com.smarttask.service.TokenService;
import com.smarttask.security.JwtTokenProvider;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    
    private final AuthService authService;
    private final TokenService tokenService;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthController(AuthService authService, TokenService tokenService, JwtTokenProvider jwtTokenProvider) {
        this.authService = authService;
        this.tokenService = tokenService;
        this.jwtTokenProvider = jwtTokenProvider;
    }
    
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletResponse response) {
        
        AuthResponse authResponse = authService.register(request);
        
        // Create and set access token cookie
        String accessToken = jwtTokenProvider.createAccessToken(
                authResponse.getUser().getId(), 
                authResponse.getUser().getUsername());
        setAccessTokenCookie(response, accessToken);
        
        // Create and set refresh token cookie
        String refreshToken = tokenService.createRefreshToken(authResponse.getUser().getId());
        setRefreshTokenCookie(response, refreshToken);
        
        return ResponseEntity.ok(authResponse);
    }
    
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response) {
        
        AuthResponse authResponse = authService.login(request);
        
        // Create and set access token cookie
        String accessToken = jwtTokenProvider.createAccessToken(
                authResponse.getUser().getId(), 
                authResponse.getUser().getUsername());
        setAccessTokenCookie(response, accessToken);
        
        // Create and set refresh token cookie
        String refreshToken = tokenService.createRefreshToken(authResponse.getUser().getId());
        setRefreshTokenCookie(response, refreshToken);
        
        return ResponseEntity.ok(authResponse);
    }
    
    @PostMapping("/refresh")
    public ResponseEntity<Void> refresh(
            @CookieValue(name = "REFRESH_TOKEN", required = false) String refreshToken,
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken,
            HttpServletResponse response) {
        
        if (refreshToken == null || !tokenService.isTokenValid(refreshToken)) {
            return ResponseEntity.status(401).build();
        }
        
        Optional<Long> userIdOpt = tokenService.getUserIdFromToken(refreshToken);
        if (userIdOpt.isEmpty()) {
            return ResponseEntity.status(401).build();
        }
        
        Long userId = userIdOpt.get();
        
        // Rotate tokens (revoke old, create new)
        tokenService.rotateRefreshToken(refreshToken, userId);
        
        // Create new access token
        String username = jwtTokenProvider.getUsernameFromToken(accessToken);
        String newAccessToken = jwtTokenProvider.createAccessToken(userId, username);
        setAccessTokenCookie(response, newAccessToken);
        
        // Create new refresh token
        String newRefreshToken = tokenService.createRefreshToken(userId);
        setRefreshTokenCookie(response, newRefreshToken);
        
        return ResponseEntity.noContent().build();
    }
    
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = "REFRESH_TOKEN", required = false) String refreshToken,
            HttpServletResponse response) {
        
        if (refreshToken != null) {
            tokenService.revokeRefreshToken(refreshToken);
        }
        
        clearCookies(response);
        
        return ResponseEntity.noContent().build();
    }
    
    @GetMapping("/me")
    public ResponseEntity<UserDTO> getCurrentUser(
            @CookieValue(name = "ACCESS_TOKEN", required = false) String accessToken) {
        
        if (accessToken == null || !tokenService.isTokenValid(accessToken)) {
            return ResponseEntity.status(401).build();
        }
        
        Optional<Long> userIdOpt = tokenService.getUserIdFromToken(accessToken);
        if (userIdOpt.isEmpty()) {
            return ResponseEntity.status(401).build();
        }
        
        UserDTO user = authService.getCurrentUser(userIdOpt.get());
        return ResponseEntity.ok(user);
    }
    
    private void setAccessTokenCookie(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie("ACCESS_TOKEN", token);
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // Set to true in production with HTTPS
        cookie.setPath("/");
        cookie.setMaxAge((int) (jwtTokenProvider.getAccessTokenValidity() / 1000));
        response.addCookie(cookie);
    }
    
    private void setRefreshTokenCookie(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie("REFRESH_TOKEN", token);
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // Set to true in production with HTTPS
        cookie.setPath("/");
        cookie.setMaxAge((int) (jwtTokenProvider.getRefreshTokenValidity() / 1000));
        response.addCookie(cookie);
    }
    
    private void clearCookies(HttpServletResponse response) {
        Cookie accessCookie = new Cookie("ACCESS_TOKEN", null);
        accessCookie.setHttpOnly(true);
        accessCookie.setSecure(false);
        accessCookie.setPath("/");
        accessCookie.setMaxAge(0);
        response.addCookie(accessCookie);
        
        Cookie refreshCookie = new Cookie("REFRESH_TOKEN", null);
        refreshCookie.setHttpOnly(true);
        refreshCookie.setSecure(false);
        refreshCookie.setPath("/");
        refreshCookie.setMaxAge(0);
        response.addCookie(refreshCookie);
    }
}