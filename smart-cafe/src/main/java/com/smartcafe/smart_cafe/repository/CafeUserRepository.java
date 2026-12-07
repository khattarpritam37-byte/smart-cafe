package com.smartcafe.smart_cafe.repository;

import com.smartcafe.smart_cafe.entity.CafeUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CafeUserRepository extends JpaRepository<CafeUser, Long> {
    Optional<CafeUser> findByEmailIgnoreCase(String email);
    Optional<CafeUser> findByPhone(String phone);
}