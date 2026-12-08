package com.cementerp.auth.service;

import com.cementerp.auth.dto.AuthDtos;
import com.cementerp.auth.entity.Role;
import com.cementerp.auth.entity.User;
import com.cementerp.auth.mapper.UserMapper;
import com.cementerp.auth.repository.RefreshTokenRepository;
import com.cementerp.auth.repository.RoleRepository;
import com.cementerp.auth.repository.UserRepository;
import com.cementerp.common.exception.BusinessRuleException;
import com.cementerp.common.exception.ResourceNotFoundException;
import com.cementerp.common.pagination.PagedResponse;
import com.cementerp.common.plant.Plant;
import com.cementerp.common.plant.PlantService;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserManagementService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PlantService plantService;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    public UserManagementService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PlantService plantService,
            PasswordEncoder passwordEncoder,
            UserMapper userMapper) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.plantService = plantService;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuthDtos.UserProfileDto> listUsers(String search, Boolean active, Pageable pageable) {
        Page<AuthDtos.UserProfileDto> page = userRepository.searchUsers(search, active, pageable)
                .map(userMapper::toProfileDto);
        return PagedResponse.from(page);
    }

    @Transactional(readOnly = true)
    public List<AuthDtos.RoleDto> listRoles() {
        return roleRepository.findAllByOrderByNameAsc().stream()
                .map(userMapper::toRoleDto)
                .toList();
    }

    @Transactional
    public AuthDtos.UserProfileDto createUser(AuthDtos.CreateUserRequest request) {
        String normalizedUsername = request.username().trim().toLowerCase();
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByUsernameIgnoreCase(normalizedUsername)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "USERNAME_EXISTS", "Username already exists: " + normalizedUsername);
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Email already exists: " + normalizedEmail);
        }

        Plant plant = plantService.getActivePlantOrThrow(request.plantId());
        Set<Role> roles = resolveRoles(request.roles());

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setEmail(normalizedEmail);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setPlant(plant);
        user.setRoles(roles);
        user.setActive(true);

        User saved = userRepository.save(user);
        return userMapper.toProfileDto(saved);
    }

    @Transactional
    public AuthDtos.UserProfileDto updateUser(Long id, AuthDtos.UpdateUserRequest request) {
        User user = userRepository.findWithRolesAndPlantById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));

        String normalizedEmail = request.email().trim().toLowerCase();
        if (!user.getEmail().equalsIgnoreCase(normalizedEmail) && userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BusinessRuleException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Email already exists: " + normalizedEmail);
        }

        Plant plant = plantService.getActivePlantOrThrow(request.plantId());
        Set<Role> roles = resolveRoles(request.roles());

        boolean wasActive = user.isActive();
        user.setEmail(normalizedEmail);
        user.setFullName(request.fullName().trim());
        user.setPlant(plant);
        user.setRoles(roles);
        user.setActive(request.active());

        User saved = userRepository.save(user);
        if (wasActive && !request.active()) {
            refreshTokenRepository.revokeAllActiveByUserId(saved.getId(), Instant.now());
        }
        return userMapper.toProfileDto(saved);
    }

    private Set<Role> resolveRoles(Set<String> roleNames) {
        Set<String> normalized = roleNames.stream()
                .map(name -> name.trim().toUpperCase())
                .collect(Collectors.toSet());
        List<Role> found = roleRepository.findByNameIn(normalized);
        if (found.size() != normalized.size()) {
            throw new BusinessRuleException("INVALID_ROLE", "One or more specified roles do not exist");
        }
        return new HashSet<>(found);
    }
}
