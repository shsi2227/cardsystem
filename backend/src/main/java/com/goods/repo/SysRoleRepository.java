package com.goods.repo;

import com.goods.entity.SysRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SysRoleRepository extends JpaRepository<SysRole, Long> {
    Optional<SysRole> findByRoleKey(String roleKey);
    boolean existsByRoleKey(String roleKey);
}
