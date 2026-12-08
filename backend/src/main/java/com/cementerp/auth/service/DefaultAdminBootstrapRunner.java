package com.cementerp.auth.service;

import com.cementerp.auth.entity.Role;
import com.cementerp.auth.entity.User;
import com.cementerp.auth.repository.RoleRepository;
import com.cementerp.auth.repository.UserRepository;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DefaultAdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DefaultAdminBootstrapRunner.class);

    private final boolean enabled;
    private final String username;
    private final String email;
    private final String password;
    private final String fullName;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PlantService plantService;
    private final PasswordEncoder passwordEncoder;

    public DefaultAdminBootstrapRunner(
            @Value("${app.bootstrap.admin.enabled:false}") boolean enabled,
            @Value("${app.bootstrap.admin.username:admin}") String username,
            @Value("${app.bootstrap.admin.email:admin@cementerp.local}") String email,
            @Value("${app.bootstrap.admin.password:Admin@123}") String password,
            @Value("${app.bootstrap.admin.full-name:System Administrator}") String fullName,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PlantService plantService,
            PasswordEncoder passwordEncoder) {
        this.enabled = enabled;
        this.username = username;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.plantService = plantService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled || userRepository.count() > 0) {
            return;
        }
        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new IllegalStateException("ADMIN role not seeded by Flyway"));
        Plant defaultPlant = plantService.getDefaultPlantOrThrow();

        User admin = new User();
        admin.setUsername(username.trim().toLowerCase());
        admin.setEmail(email.trim().toLowerCase());
        admin.setFullName(fullName);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setPlant(defaultPlant);
        admin.setRoles(Set.of(adminRole));
        admin.setActive(true);

        userRepository.save(admin);
        log.info("Bootstrapped initial ADMIN user '{}' for plant '{}'", admin.getUsername(), defaultPlant.getCode());
    }
}
