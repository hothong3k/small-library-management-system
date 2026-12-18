package com.library.loan;

import com.library.book.CopyStatus;
import java.math.BigDecimal;

/**
 * Represents the physical condition of a returned copy and maps it to its penalty and next {@link CopyStatus}.
 */
public enum ReturnCondition {
    GOOD(BigDecimal.ZERO, CopyStatus.AVAILABLE),
    DAMAGED(new BigDecimal("50000"), CopyStatus.DAMAGED),
    LOST(new BigDecimal("200000"), CopyStatus.LOST);

    private final BigDecimal penaltyAmount;
    private final CopyStatus nextCopyStatus;

    ReturnCondition(BigDecimal penaltyAmount, CopyStatus nextCopyStatus) {
        this.penaltyAmount = penaltyAmount;
        this.nextCopyStatus = nextCopyStatus;
    }

    public BigDecimal getPenaltyAmount() {
        return penaltyAmount;
    }

    public CopyStatus toCopyStatus() {
        return nextCopyStatus;
    }
}
