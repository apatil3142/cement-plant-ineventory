package com.cementerp.auth.repository;

import com.cementerp.auth.entity.Role;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(String name);
    List<Role> findByNameIn(Set<String> names);
    List<Role> findAllByOrderByNameAsc();
}
