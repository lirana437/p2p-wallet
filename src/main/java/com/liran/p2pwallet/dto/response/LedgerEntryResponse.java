package com.liran.p2pwallet.dto.response;

import com.liran.p2pwallet.entity.enums.EntryType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
public class LedgerEntryResponse {
    private Long id;
    private Long walletId;
    private Long transferId;
    private BigDecimal amount;
    private BigDecimal exchangeRate;
    private EntryType entryType;
    private LocalDateTime createdAt;
}
