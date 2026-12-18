package com.library.loan;

import static org.assertj.core.api.Assertions.assertThat;

import com.library.member.MemberType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class FineCalculationStrategyTest {

    @Test
    void standardStrategyCalculatesLinearDailyFine() {
        FineCalculationStrategy strategy = new StandardFineStrategy();

        assertThat(strategy.supports(MemberType.STANDARD)).isTrue();
        assertThat(strategy.supports(MemberType.STUDENT)).isFalse();
        assertThat(strategy.calculateFine(-2)).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(strategy.calculateFine(0)).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(strategy.calculateFine(1)).isEqualByComparingTo("5000");
        assertThat(strategy.calculateFine(4)).isEqualByComparingTo("20000");
    }

    @Test
    void studentStrategyCalculatesDiscountedDailyFine() {
        FineCalculationStrategy strategy = new StudentFineStrategy();

        assertThat(strategy.supports(MemberType.STUDENT)).isTrue();
        assertThat(strategy.supports(MemberType.STANDARD)).isFalse();
        assertThat(strategy.calculateFine(0)).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(strategy.calculateFine(3)).isEqualByComparingTo("9000");
    }

    @Test
    void vipStrategyAppliesThreeGraceDaysBeforeCharging() {
        FineCalculationStrategy strategy = new VipFineStrategy();

        assertThat(strategy.supports(MemberType.VIP)).isTrue();
        assertThat(strategy.calculateFine(0)).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(strategy.calculateFine(3)).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(strategy.calculateFine(4)).isEqualByComparingTo("5000");
        assertThat(strategy.calculateFine(5)).isEqualByComparingTo("10000");
    }

    @Test
    void progressiveStrategyEscalatesRateAfterFirstSevenDays() {
        FineCalculationStrategy strategy = new ProgressiveFineStrategy();

        assertThat(strategy.calculateFine(0)).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(strategy.calculateFine(7)).isEqualByComparingTo("35000");
        assertThat(strategy.calculateFine(10)).isEqualByComparingTo("65000");
    }
}
