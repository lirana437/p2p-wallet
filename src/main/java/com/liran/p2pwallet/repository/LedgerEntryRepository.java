package com.liran.p2pwallet.repository;


import com.liran.p2pwallet.dto.response.LedgerEntryResponse;
import com.liran.p2pwallet.entity.LedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LedgerEntryRepository extends JpaRepository<LedgerEntry,Long> {
    List<LedgerEntry> findAllByWalletIdOrderByCreatedAtDesc(Long walletId);
}
