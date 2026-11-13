package com.example.demo.dao;

import com.example.demo.entity.Users;
import com.example.demo.entity.enums.Role;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRegLoginRepo
        extends JpaRepository<Users, UUID>, JpaSpecificationExecutor<Users> {

    @Modifying
    @Transactional
    @Query("UPDATE Users u SET u.isEnabled = :isEnabled WHERE u.id = :userId")
    void updateActive(@Param("userId") UUID userId, @Param("isEnabled") Boolean isEnabled);

    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN TRUE ELSE FALSE END FROM Users u WHERE u.email = :email")
    boolean findIfUserExists(@Param("email") String email);

    /** Legacy convenience accessor used by filter + legacy service code. */
    Users findByEmail(String email);

    Optional<Users> findOptionalByEmail(String email);

    Page<Users> findByRole(Role role, Pageable pageable);

    long countByRole(Role role);

    @Modifying
    @Transactional
    @Query("UPDATE Users u SET u.password = :password WHERE u.email = :email")
    Integer updateUserPswrd(@Param("password") String newPswrd, @Param("email") String email);

    @Modifying
    @Transactional
    @Query("UPDATE Users u SET u.role = :role WHERE u.id = :userId")
    int updateUserRole(@Param("userId") UUID userId, @Param("role") Role role);
}
