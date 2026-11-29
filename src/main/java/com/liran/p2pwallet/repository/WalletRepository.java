package com.liran.p2pwallet.repository;


import com.liran.p2pwallet.entity.Wallet;
import com.liran.p2pwallet.entity.enums.Currency;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WalletRepository extends JpaRepository<Wallet,Long> {
    boolean existsByUserIdAndCurrency(Long userId, Currency currency);
    List<Wallet> getWalletsByUserId(Long userId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.id = :id")
    Optional<Wallet> findByIdWithLock(@Param("id") Long id);



}
