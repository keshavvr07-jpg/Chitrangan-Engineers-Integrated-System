package com.fabrication.repository;

import com.fabrication.entity.AppUser;
import com.fabrication.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long>, JpaSpecificationExecutor<AppUser> {
    Optional<AppUser> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRole(Role role);
    long countByRole(Role role);
    List<AppUser> findByRoleOrderByFullNameAsc(Role role);
    List<AppUser> findByRoleAndEnabledTrueOrderByFullNameAsc(Role role);
}
