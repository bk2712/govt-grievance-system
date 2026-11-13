package com.example.demo.dao;

import com.example.demo.entity.Transactions;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface TransactionRepo extends JpaRepository<Transactions, UUID> {
    @Query("Select t.id from Transactions t where t.applicationId.id= :applicationId")
    UUID getIdByApplicationId(@Param("applicationId") UUID applicationId);

    @Query("select (count(t) > 0) from Transactions t where t.applicationId.id = :applicationId")
    boolean existsByApplicationId(@Param("applicationId") UUID applicationId);
}
