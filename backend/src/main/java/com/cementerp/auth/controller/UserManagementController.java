package com.cementerp.auth.controller;

import com.cementerp.auth.dto.AuthDtos;
import com.cementerp.auth.service.UserManagementService;
import com.cementerp.common.pagination.PagedResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserManagementController {

    private final UserManagementService userManagementService;

    public UserManagementController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('USER_READ')")
    public PagedResponse<AuthDtos.UserProfileDto> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return userManagementService.listUsers(search, active, pageable);
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('USER_READ')")
    public List<AuthDtos.RoleDto> listRoles() {
        return userManagementService.listRoles();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('USER_WRITE')")
    public AuthDtos.UserProfileDto createUser(@Valid @RequestBody AuthDtos.CreateUserRequest request) {
        return userManagementService.createUser(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USER_WRITE')")
    public AuthDtos.UserProfileDto updateUser(
            @PathVariable Long id,
            @Valid @RequestBody AuthDtos.UpdateUserRequest request) {
        return userManagementService.updateUser(id, request);
    }
}
