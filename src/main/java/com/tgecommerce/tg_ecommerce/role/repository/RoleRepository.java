package com.tgecommerce.tg_ecommerce.role.repository;

import com.tgecommerce.tg_ecommerce.role.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    boolean exitsByName(String name);

    Optional<Role> findByName(String name);


    boolean existsByName(String normalizedName);
}
