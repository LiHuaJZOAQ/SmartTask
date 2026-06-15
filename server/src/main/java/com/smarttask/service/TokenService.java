package com.smarttask.service;

import java.util.Optional;

public interface TokenService {
    String createRefreshToken(Long userId);
    Optional<String> rotateRefreshToken(String oldToken, Long userId);
    void revokeRefreshToken(String token);
    Optional<Long> getUserIdFromToken(String token);
    boolean isTokenValid(String token);
}