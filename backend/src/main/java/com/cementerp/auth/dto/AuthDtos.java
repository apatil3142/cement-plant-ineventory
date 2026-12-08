package com.cementerp.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Set;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password) {
    }

    public record AuthResponse(
            String accessToken,
            long expiresInSeconds,
            UserProfileDto user) {
    }

    public record UserProfileDto(
            Long id,
            String username,
            String email,
            String fullName,
            Long plantId,
            String plantCode,
            String plantName,
            boolean active,
            List<String> roles,
            List<String> permissions,
            Instant createdAt) {
    }

    public record RoleDto(
            Long id,
            String name,
            String description,
            List<String> permissions) {
    }

    public record CreateUserRequest(
            @NotBlank @Size(min = 3, max = 60) String username,
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotNull Long plantId,
            @NotEmpty Set<String> roles) {
    }

    public record UpdateUserRequest(
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Size(max = 120) String fullName,
            @NotNull Long plantId,
            @NotEmpty Set<String> roles,
            boolean active) {
    }
}
