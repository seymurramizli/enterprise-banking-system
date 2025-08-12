package com.banking.auth.service;

import com.banking.auth.repository.RefreshTokenRepository;
import com.banking.common.repository.UserRepository;
import com.banking.common.enums.RefreshTokenStatus;
import com.banking.common.model.RefreshToken;
import com.banking.common.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    @Value("${jwt.refresh-token-expiration-ms}")
    private Long refreshTokenDurationMs;

    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;

    public RefreshToken createRefreshToken(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setExpiryDate(Instant.now().plusMillis(refreshTokenDurationMs));
        refreshToken.setToken(UUID.randomUUID().toString());

        refreshToken = refreshTokenRepository.save(refreshToken);
        return refreshToken;
    }

    public RefreshToken verifyRefreshToken(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Refresh token not found"));

        if (refreshToken.getStatus() != RefreshTokenStatus.ACTIVE) {
            throw new RuntimeException("Refresh token is " + refreshToken.getStatus());
        }

        if (refreshToken.getExpiryDate().compareTo(Instant.now()) < 0) {
            refreshToken.setStatus(RefreshTokenStatus.EXPIRED);
            refreshTokenRepository.save(refreshToken);
            throw new RuntimeException("Refresh token was expired.");
        }

        return refreshToken;
    }

    public RefreshToken rotateRefreshToken(RefreshToken oldToken) {
        // Mark the old token as rotated
        oldToken.setStatus(RefreshTokenStatus.ROTATED);

        // Create a new token
        RefreshToken newToken = new RefreshToken();
        newToken.setUser(oldToken.getUser());
        newToken.setExpiryDate(Instant.now().plusSeconds(refreshTokenDurationMs / 1000));
        newToken.setToken(UUID.randomUUID().toString());
        newToken.setStatus(RefreshTokenStatus.ACTIVE);

        // Link the old token to the new one
        oldToken.setReplacedByToken(newToken);

        // Save both tokens
        refreshTokenRepository.save(oldToken);

        return newToken;
    }
}