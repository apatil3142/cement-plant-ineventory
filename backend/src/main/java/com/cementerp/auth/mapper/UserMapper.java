package com.cementerp.auth.mapper;

import com.cementerp.auth.dto.AuthDtos;
import com.cementerp.auth.entity.Permission;
import com.cementerp.auth.entity.Role;
import com.cementerp.auth.entity.User;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserMapper {

    @Mapping(target = "plantId", source = "plant.id")
    @Mapping(target = "plantCode", source = "plant.code")
    @Mapping(target = "plantName", source = "plant.name")
    @Mapping(target = "roles", expression = "java(extractRoles(user))")
    @Mapping(target = "permissions", expression = "java(extractPermissions(user))")
    AuthDtos.UserProfileDto toProfileDto(User user);

    @Mapping(target = "permissions", expression = "java(extractRolePermissions(role))")
    AuthDtos.RoleDto toRoleDto(Role role);

    default List<String> extractRoles(User user) {
        return user.getRoles().stream()
                .map(Role::getName)
                .sorted()
                .toList();
    }

    default List<String> extractPermissions(User user) {
        return user.getRoles().stream()
                .flatMap(role -> role.getPermissions().stream())
                .map(Permission::getCode)
                .distinct()
                .sorted()
                .toList();
    }

    default List<String> extractRolePermissions(Role role) {
        return role.getPermissions().stream()
                .map(Permission::getCode)
                .sorted()
                .toList();
    }
}
