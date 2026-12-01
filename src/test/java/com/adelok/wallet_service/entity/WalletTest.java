package com.adelok.wallet_service.entity;

import com.adelok.wallet_service.entity.enumerated.WalletStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WalletTest {

    @Test
    @DisplayName("getTotalBalance: возвращает сумму available и held")
    void getTotalBalance_shouldReturnSumOfBalances() {
        Wallet wallet = Wallet.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .availableBalance(new BigDecimal("500.00"))
                .heldBalance(new BigDecimal("300.00"))
                .status(WalletStatus.ACTIVE)
                .build();

        BigDecimal total = wallet.getTotalBalance();

        // then
        assertThat(total).isEqualByComparingTo("800.00");
    }

    @Test
    @DisplayName("getTotalBalance: возвращает 0 если оба баланса нулевые")
    void getTotalBalance_shouldReturnZero_whenBothBalancesAreZero() {
        // given
        Wallet wallet = Wallet.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .status(WalletStatus.ACTIVE)
                .build();

        // when
        BigDecimal total = wallet.getTotalBalance();

        // then
        assertThat(total).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Wallet: имеет статус ACTIVE по умолчанию")
    void wallet_shouldHaveActiveStatusByDefault() {
        // given & when
        Wallet wallet = Wallet.builder()
                .id(UUID.randomUUID())
                .userId(UUID.randomUUID())
                .build();

        // then
        assertThat(wallet.getStatus()).isEqualTo(WalletStatus.ACTIVE);
        assertThat(wallet.getAvailableBalance()).isEqualByComparingTo("0.00");
        assertThat(wallet.getHeldBalance()).isEqualByComparingTo("0.00");
    }
}