package com.library.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.library.common.exception.BusinessRuleException;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MemberTest {

    private LocalDate today;
    private Member standardMember;

    @BeforeEach
    void setUp() {
        today = LocalDate.of(2026, 12, 18);
        standardMember = new Member(
                "MEM-001",
                "Nguyen Van A",
                "a.nguyen@example.com",
                "0901234567",
                MemberType.STANDARD,
                LocalDate.of(2026, 12, 31)
        );
    }

    @Test
    void validateCanBorrowPassesOnExactExpiryAndFineThresholdBoundaries() {
        LocalDate exactExpiryDate = LocalDate.of(2026, 12, 31);

        assertThatCode(() -> standardMember.validateCanBorrow(
                2,
                Member.MAX_ALLOWED_UNPAID_FINE,
                exactExpiryDate
        )).doesNotThrowAnyException();
    }

    @Test
    void validateCanBorrowFailsWhenCardExpiredByOneDay() {
        LocalDate dayAfterExpiry = LocalDate.of(2027, 1, 1);

        assertThatThrownBy(() -> standardMember.validateCanBorrow(0, BigDecimal.ZERO, dayAfterExpiry))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void validateCanBorrowFailsWhenSuspendedOrMarkedExpired() {
        standardMember.suspend();

        assertThatThrownBy(() -> standardMember.validateCanBorrow(0, BigDecimal.ZERO, today))
                .isInstanceOf(BusinessRuleException.class);

        Member expiredMember = new Member(
                "MEM-002",
                "Tran Van B",
                "b.tran@example.com",
                null,
                MemberType.STUDENT,
                LocalDate.of(2026, 12, 17)
        );
        expiredMember.markAsExpired(today);

        assertThat(expiredMember.getStatus()).isEqualTo(MemberStatus.EXPIRED);
        assertThatThrownBy(() -> expiredMember.validateCanBorrow(0, BigDecimal.ZERO, today))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void validateCanBorrowFailsWhenBorrowLimitReached() {
        assertThatThrownBy(() -> standardMember.validateCanBorrow(3, BigDecimal.ZERO, today))
                .isInstanceOf(BusinessRuleException.class);

        Member student = new Member(
                "MEM-003", "Le Thi C", "c.le@example.com", null, MemberType.STUDENT, today.plusDays(30));
        assertThatCode(() -> student.validateCanBorrow(4, BigDecimal.ZERO, today))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> student.validateCanBorrow(5, BigDecimal.ZERO, today))
                .isInstanceOf(BusinessRuleException.class);

        Member vip = new Member(
                "MEM-004", "Pham Van D", "d.pham@example.com", null, MemberType.VIP, today.plusDays(30));
        assertThatCode(() -> vip.validateCanBorrow(7, BigDecimal.ZERO, today))
                .doesNotThrowAnyException();
        assertThatThrownBy(() -> vip.validateCanBorrow(8, BigDecimal.ZERO, today))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void validateCanBorrowFailsWhenUnpaidFinesExceedAllowedThreshold() {
        BigDecimal overLimit = Member.MAX_ALLOWED_UNPAID_FINE.add(BigDecimal.ONE);

        assertThatThrownBy(() -> standardMember.validateCanBorrow(0, overLimit, today))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void validateCanRenewPassesWithinFineLimitAndFailsWhenSuspendedOrOverFineLimit() {
        assertThatCode(() -> standardMember.validateCanRenew(Member.MAX_ALLOWED_UNPAID_FINE, today))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> standardMember.validateCanRenew(new BigDecimal("50001"), today))
                .isInstanceOf(BusinessRuleException.class);

        standardMember.suspend();
        assertThatThrownBy(() -> standardMember.validateCanRenew(BigDecimal.ZERO, today))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void renewMembershipReactivatesExpiredCardAndRejectsSuspendedCard() {
        Member expiredMember = new Member(
                "MEM-005",
                "Hoang Van E",
                "e.hoang@example.com",
                null,
                MemberType.STANDARD,
                today.minusDays(2)
        );
        expiredMember.markAsExpired(today);

        LocalDate nextYear = today.plusYears(1);
        expiredMember.renewMembership(nextYear);

        assertThat(expiredMember.getStatus()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(expiredMember.getExpiredAt()).isEqualTo(nextYear);

        assertThatThrownBy(() -> expiredMember.renewMembership(nextYear))
                .isInstanceOf(BusinessRuleException.class);

        expiredMember.suspend();
        assertThatThrownBy(() -> expiredMember.renewMembership(nextYear.plusMonths(6)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void activateFailsWhenCardIsAlreadyPastExpiry() {
        Member pastDueCard = new Member(
                "MEM-006",
                "Vo Thi F",
                "f.vo@example.com",
                null,
                MemberType.STANDARD,
                today.minusDays(1)
        );
        pastDueCard.suspend();

        assertThatThrownBy(() -> pastDueCard.activate(today))
                .isInstanceOf(BusinessRuleException.class);
    }
}
