package com.liran.p2pwallet.repository;

import com.liran.p2pwallet.dto.response.WalletResponse;
import com.liran.p2pwallet.entity.Wallet;
import com.liran.p2pwallet.entity.enums.Currency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WalletRepository extends JpaRepository<Wallet,Long> {
    public boolean existsByUserIdAndCurrency(Long userId, Currency currency);
    public List<Wallet> getWalletsByUserId(Long userId);
}
