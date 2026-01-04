package com.example.demo.dao;

import com.example.demo.entity.Users;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserRegLoginRepo extends JpaRepository<Users, UUID> {

    @Modifying
    @Transactional
    @Query("UPDATE Users u SET u.isEnabled= :isEnabled WHERE u.id= :userId")
    void updateActive(@Param("userId") UUID userId, @Param("isEnabled") Boolean isEnabled);

    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM Users u WHERE u.email = :email")
    boolean findIfUserExists(String email);

    Users findByEmail(String email);

    @Modifying
    @Transactional
    @Query("UPDATE Users u SET u.password = :password WHERE u.email = :email")
    Integer updateUserPswrd(@Param("password") String newPswrd, @Param("email") String email);
}
