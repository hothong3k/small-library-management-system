package com.library.member;

/**
 * Defines membership tiers along with their borrowing limit and default loan duration.
 */
public enum MemberType {
    STANDARD(3, 14),
    STUDENT(5, 21),
    VIP(8, 30);

    private final int maxBorrowLimit;
    private final int loanDurationDays;

    MemberType(int maxBorrowLimit, int loanDurationDays) {
        this.maxBorrowLimit = maxBorrowLimit;
        this.loanDurationDays = loanDurationDays;
    }

    public int getMaxBorrowLimit() {
        return maxBorrowLimit;
    }

    public int getLoanDurationDays() {
        return loanDurationDays;
    }
}
