package com.cementerp.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.cementerp.auth.entity.Permission;
import com.cementerp.auth.entity.Role;
import com.cementerp.auth.entity.User;
import com.cementerp.auth.security.JwtProperties;
import com.cementerp.auth.security.JwtService;
import com.cementerp.common.plant.Plant;
import io.jsonwebtoken.Claims;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties(
                "Y2VtZW50LWVycC10ZXN0LXNlY3JldC1rZXktdGhhdC1pcy1hdC1sZWFzdC0yNTYtYml0cy1sb25n",
                15,
                7,
                "cement_erp_refresh",
                false);
        jwtService = new JwtService(props);
    }

    @Test
    void shouldGenerateAndValidateAccessTokenWithRolesAndPermissions() {
        Plant plant = new Plant();
        plant.setCode("PLANT-01");
        plant.setName("Main Plant");

        Permission perm = new Permission();
        perm.setCode("INVENTORY_READ");
        perm.setModule("INVENTORY");

        Role role = new Role();
        role.setName("MANAGER");
        role.setPermissions(Set.of(perm));

        User user = new User();
        user.setUsername("plant_mgr");
        user.setEmail("mgr@cementerp.local");
        user.setFullName("Plant Manager");
        user.setPlant(plant);
        user.setRoles(Set.of(role));

        String token = jwtService.generateAccessToken(user);
        Claims claims = jwtService.parseAndValidate(token);

        assertThat(claims.getSubject()).isEqualTo("plant_mgr");
        assertThat(claims.get("roles", java.util.List.class)).containsExactly("MANAGER");
        assertThat(claims.get("perms", java.util.List.class)).containsExactly("INVENTORY_READ");
    }

    @Test
    void shouldProduceDeterministicSha256HashForRefreshTokens() {
        String raw = jwtService.generateOpaqueRefreshToken();
        assertThat(raw).isNotBlank();
        assertThat(jwtService.hashRefreshToken(raw))
                .hasSize(64)
                .isEqualTo(jwtService.hashRefreshToken(raw));
    }
}
