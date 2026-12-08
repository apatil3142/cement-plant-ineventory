package com.cementerp.auth.service;

import com.cementerp.auth.dto.AuthDtos;
import com.cementerp.auth.entity.RefreshToken;
import com.cementerp.auth.entity.User;
import com.cementerp.auth.mapper.UserMapper;
import com.cementerp.auth.repository.RefreshTokenRepository;
import com.cementerp.auth.repository.UserRepository;
import com.cementerp.auth.security.JwtService;
import com.cementerp.common.exception.ApiException;
import com.cementerp.common.exception.ResourceNotFoundException;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final UserMapper userMapper;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtService jwtService,
            UserMapper userMapper) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.userMapper = userMapper;
    }

    public record TokenBundle(AuthDtos.AuthResponse authResponse, String rawRefreshToken) {
    }

    @Transactional
    public TokenBundle login(AuthDtos.LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username().trim(), request.password()));

        User user = userRepository.findWithRolesAndPlantByUsername(request.username().trim())
                .orElseThrow(() -> new ResourceNotFoundException("User", request.username()));

        return issueTokensForUser(user);
    }

    @Transactional
    public TokenBundle refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "MISSING_REFRESH_TOKEN", "Refresh token is missing");
        }

        String hash = jwtService.hashRefreshToken(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token is invalid"));

        Instant now = Instant.now();
        if (existing.isRevoked() || existing.getExpiresAt().isBefore(now)) {
            refreshTokenRepository.revokeAllActiveByUserId(existing.getUser().getId(), now);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "EXPIRED_REFRESH_TOKEN", "Refresh token is expired or revoked");
        }

        User user = existing.getUser();
        if (!user.isActive()) {
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), now);
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED", "User account is inactive");
        }

        existing.setRevoked(true);
        existing.setRevokedAt(now);
        refreshTokenRepository.save(existing);

        return issueTokensForUser(user);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String hash = jwtService.hashRefreshToken(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            if (!token.isRevoked()) {
                token.setRevoked(true);
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserProfileDto getCurrentUserProfile(String username) {
        User user = userRepository.findWithRolesAndPlantByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", username));
        return userMapper.toProfileDto(user);
    }

    private TokenBundle issueTokensForUser(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefreshToken = jwtService.generateOpaqueRefreshToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(jwtService.hashRefreshToken(rawRefreshToken));
        refreshToken.setExpiresAt(jwtService.calculateRefreshTokenExpiry());
        refreshToken.setRevoked(false);
        refreshTokenRepository.save(refreshToken);

        AuthDtos.AuthResponse response = new AuthDtos.AuthResponse(
                accessToken,
                jwtService.getAccessTokenTtlSeconds(),
                userMapper.toProfileDto(user));
        return new TokenBundle(response, rawRefreshToken);
    }
}
