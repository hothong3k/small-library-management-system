package com.library.loan;

import com.library.book.BookCopy;
import com.library.common.entity.BaseAuditableEntity;
import com.library.common.exception.BusinessRuleException;
import com.library.common.util.DomainPreconditions;
import com.library.member.Member;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * Rich domain entity governing borrow, return, renewal, overdue detection, and fine settlement.
 */
@Entity
@Table(
        name = "loans",
        indexes = {
                @Index(name = "idx_loans_member_status", columnList = "member_id, status"),
                @Index(name = "idx_loans_member_fine_paid", columnList = "member_id, fine_paid"),
                @Index(name = "idx_loans_status_due_date", columnList = "status, due_date")
        }
)
public class Loan extends BaseAuditableEntity {

    public static final int MAX_RENEWALS = 1;
    public static final int RENEWAL_EXTENSION_DAYS = 7;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "copy_id", nullable = false)
    private BookCopy copy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "borrow_date", nullable = false)
    private LocalDate borrowDate;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "return_date")
    private LocalDate returnDate;

    @Column(name = "renewal_count", nullable = false)
    private int renewalCount;

    @Column(name = "fine_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal fineAmount = BigDecimal.ZERO;

    @Column(name = "fine_paid", nullable = false)
    private boolean finePaid;

    @Column(name = "fine_paid_at")
    private Instant finePaidAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanStatus status;

    protected Loan() {
    }

    private Loan(Member member, BookCopy copy, LocalDate borrowDate, LocalDate dueDate) {
        this.member = member;
        this.copy = copy;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.renewalCount = 0;
        this.fineAmount = BigDecimal.ZERO;
        this.finePaid = false;
        this.status = LoanStatus.BORROWED;
    }

    /**
     * Static factory method creating a valid loan, transitioning the copy to {@code BORROWED},
     * and computing the due date from the member's tier.
     */
    public static Loan borrow(Member member, BookCopy copy, LocalDate borrowDate) {
        Objects.requireNonNull(member, "Member must not be null");
        Objects.requireNonNull(copy, "BookCopy must not be null");
        Objects.requireNonNull(borrowDate, "Borrow date must not be null");

        // Guard card validity even when Loan.borrow is invoked directly without calling validateCanBorrow first
        member.validateCanRenew(BigDecimal.ZERO, borrowDate);
        copy.markAsBorrowed();

        LocalDate dueDate = borrowDate.plusDays(member.getMemberType().getLoanDurationDays());
        return new Loan(member, copy, borrowDate, dueDate);
    }

    /**
     * Completes a loan return, calculating overdue + incident fines and updating the physical copy status.
     */
    public void completeReturn(
            LocalDate returnDate,
            FineCalculationStrategy fineStrategy,
            ReturnCondition condition) {
        Objects.requireNonNull(returnDate, "Return date must not be null");
        Objects.requireNonNull(fineStrategy, "FineCalculationStrategy must not be null");
        Objects.requireNonNull(condition, "ReturnCondition must not be null");

        if (this.status == LoanStatus.RETURNED) {
            throw new BusinessRuleException("Phiếu mượn này đã được hoàn tất trả trước đó.");
        }
        if (returnDate.isBefore(this.borrowDate)) {
            throw new BusinessRuleException("Ngày trả sách không thể trước ngày mượn (" + borrowDate + ").");
        }

        long overdueDays = Math.max(0L, ChronoUnit.DAYS.between(this.dueDate, returnDate));
        BigDecimal overdueFine = overdueDays > 0
                ? DomainPreconditions.requireNonNegative(
                        fineStrategy.calculateFine(overdueDays), "Calculated overdue fine")
                : BigDecimal.ZERO;

        this.fineAmount = overdueFine.add(condition.getPenaltyAmount());
        this.returnDate = returnDate;
        this.status = LoanStatus.RETURNED;
        this.copy.markAsReturned(condition);
    }

    /**
     * Extends the due date if the loan is open, not overdue, within renewal limits, and member is eligible.
     */
    public void renew(LocalDate today, BigDecimal unpaidFines) {
        Objects.requireNonNull(today, "Current date must not be null");
        DomainPreconditions.requireNonNegative(unpaidFines, "Unpaid fines");

        if (this.status == LoanStatus.RETURNED) {
            throw new BusinessRuleException("Không thể gia hạn phiếu mượn đã trả sách.");
        }
        if (this.status == LoanStatus.OVERDUE || today.isAfter(this.dueDate)) {
            throw new BusinessRuleException("Không thể gia hạn phiếu mượn đã quá hạn (hạn trả: " + dueDate + ").");
        }
        if (this.renewalCount >= MAX_RENEWALS) {
            throw new BusinessRuleException("Phiếu mượn đã đạt giới hạn gia hạn tối đa (" + MAX_RENEWALS + " lần).");
        }

        this.member.validateCanRenew(unpaidFines, today);

        this.dueDate = this.dueDate.plusDays(RENEWAL_EXTENSION_DAYS);
        this.renewalCount++;
    }

    /**
     * Marks the full fine amount on a returned loan as paid.
     */
    public void payFine(Instant paidAt) {
        Objects.requireNonNull(paidAt, "Payment timestamp must not be null");

        if (this.status != LoanStatus.RETURNED) {
            throw new BusinessRuleException("Chỉ có thể thanh toán tiền phạt sau khi phiếu mượn đã trả sách.");
        }
        if (this.fineAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Phiếu mượn này không có tiền phạt cần thanh toán.");
        }
        if (this.finePaid) {
            throw new BusinessRuleException("Tiền phạt của phiếu mượn này đã được thanh toán trước đó.");
        }

        this.finePaid = true;
        this.finePaidAt = paidAt;
    }

    /**
     * Real-time source of truth for overdue status regardless of whether {@link #status} has synced.
     */
    public boolean isOverdue(LocalDate today) {
        Objects.requireNonNull(today, "Current date must not be null");
        return this.returnDate == null && today.isAfter(this.dueDate);
    }

    /**
     * Transitions an open past-due loan to {@link LoanStatus#OVERDUE} (for scheduled batch sync).
     */
    public void markAsOverdue(LocalDate today) {
        Objects.requireNonNull(today, "Current date must not be null");
        if (this.status == LoanStatus.RETURNED) {
            throw new BusinessRuleException("Không thể đánh dấu quá hạn cho phiếu mượn đã trả.");
        }
        if (!today.isAfter(this.dueDate)) {
            throw new BusinessRuleException("Phiếu mượn chưa quá hạn trả (" + dueDate + ").");
        }
        this.status = LoanStatus.OVERDUE;
    }

    public BookCopy getCopy() {
        return copy;
    }

    public Member getMember() {
        return member;
    }

    public LocalDate getBorrowDate() {
        return borrowDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public LocalDate getReturnDate() {
        return returnDate;
    }

    public int getRenewalCount() {
        return renewalCount;
    }

    public BigDecimal getFineAmount() {
        return fineAmount;
    }

    public boolean isFinePaid() {
        return finePaid;
    }

    public Instant getFinePaidAt() {
        return finePaidAt;
    }

    public LoanStatus getStatus() {
        return status;
    }
}
