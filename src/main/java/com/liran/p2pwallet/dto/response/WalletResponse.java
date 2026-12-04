package com.liran.p2pwallet.dto.response;

import com.liran.p2pwallet.entity.enums.Currency;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@Builder
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class WalletResponse {
    private Long id;
    private Long userId;
    private Currency currency;
    private BigDecimal balance;
    private LocalDateTime createdAt;
}
