package com.library.loan;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.library.book.Book;
import com.library.book.BookCopy;
import com.library.book.Category;
import com.library.book.CopyStatus;
import com.library.common.exception.BusinessRuleException;
import com.library.member.Member;
import com.library.member.MemberType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LoanTest {

    private LocalDate borrowDate;
    private Book book;
    private BookCopy copy;
    private Member standardMember;
    private FineCalculationStrategy standardFineStrategy;

    @BeforeEach
    void setUp() {
        borrowDate = LocalDate.of(2026, 12, 1);
        Category category = new Category("Computer Science", "Programming and software design");
        book = new Book(
                "978-0134685991",
                "Effective Java",
                "Joshua Bloch",
                "Addison-Wesley",
                2018,
                category
        );
        copy = new BookCopy(book, "BC-100", "Shelf B-2");
        standardMember = new Member(
                "MEM-100",
                "Nguyen Van A",
                "a.nguyen@example.com",
                "0900000001",
                MemberType.STANDARD,
                LocalDate.of(2027, 12, 31)
        );
        standardFineStrategy = new StandardFineStrategy();
    }

    @Test
    void borrowCreatesBorrowedLoanAndCalculatesDueDateByMemberTier() {
        Loan standardLoan = Loan.borrow(standardMember, copy, borrowDate);

        assertThat(standardLoan.getStatus()).isEqualTo(LoanStatus.BORROWED);
        assertThat(standardLoan.getDueDate()).isEqualTo(borrowDate.plusDays(14));
        assertThat(standardLoan.getFineAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(standardLoan.isFinePaid()).isFalse();
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.BORROWED);

        Member student = new Member(
                "MEM-101", "Student", "s@example.com", null, MemberType.STUDENT, borrowDate.plusYears(1));
        BookCopy studentCopy = new BookCopy(book, "BC-101");
        assertThat(Loan.borrow(student, studentCopy, borrowDate).getDueDate())
                .isEqualTo(borrowDate.plusDays(21));

        Member vip = new Member(
                "MEM-102", "VIP", "v@example.com", null, MemberType.VIP, borrowDate.plusYears(1));
        BookCopy vipCopy = new BookCopy(book, "BC-102");
        assertThat(Loan.borrow(vip, vipCopy, borrowDate).getDueDate())
                .isEqualTo(borrowDate.plusDays(30));
    }

    @Test
    void borrowFailsWhenCopyIsUnavailableOrMemberIsSuspended() {
        Loan.borrow(standardMember, copy, borrowDate);
        Member anotherMember = new Member(
                "MEM-103", "B", "b@example.com", null, MemberType.STANDARD, borrowDate.plusYears(1));

        assertThatThrownBy(() -> Loan.borrow(anotherMember, copy, borrowDate))
                .isInstanceOf(BusinessRuleException.class);

        anotherMember.suspend();
        BookCopy availableCopy = new BookCopy(book, "BC-103");
        assertThatThrownBy(() -> Loan.borrow(anotherMember, availableCopy, borrowDate))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void completeReturnOnDueDateInGoodConditionChargesZeroFine() {
        Loan loan = Loan.borrow(standardMember, copy, borrowDate);
        LocalDate exactDueDate = loan.getDueDate();

        loan.completeReturn(exactDueDate, standardFineStrategy, ReturnCondition.GOOD);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.RETURNED);
        assertThat(loan.getReturnDate()).isEqualTo(exactDueDate);
        assertThat(loan.getFineAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
        assertThat(loan.isOverdue(exactDueDate.plusDays(5))).isFalse();
    }

    @Test
    void completeReturnOneDayLateChargesDailyFine() {
        Loan loan = Loan.borrow(standardMember, copy, borrowDate);
        LocalDate oneDayLate = loan.getDueDate().plusDays(1);

        loan.completeReturn(oneDayLate, standardFineStrategy, ReturnCondition.GOOD);

        assertThat(loan.getFineAmount()).isEqualByComparingTo("5000");
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.RETURNED);
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
    }

    @Test
    void completeReturnCombinesOverdueAndIncidentPenalties() {
        Loan loan = Loan.borrow(standardMember, copy, borrowDate);
        LocalDate twoDaysLate = loan.getDueDate().plusDays(2);

        loan.completeReturn(twoDaysLate, standardFineStrategy, ReturnCondition.DAMAGED);

        // 2 * 5000 + 50000 = 60000
        assertThat(loan.getFineAmount()).isEqualByComparingTo("60000");
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.DAMAGED);

        BookCopy lostCopy = new BookCopy(book, "BC-200");
        Loan lostLoan = Loan.borrow(standardMember, lostCopy, borrowDate);
        lostLoan.completeReturn(lostLoan.getDueDate(), standardFineStrategy, ReturnCondition.LOST);

        assertThat(lostLoan.getFineAmount()).isEqualByComparingTo("200000");
        assertThat(lostCopy.getStatus()).isEqualTo(CopyStatus.LOST);
    }

    @Test
    void completeReturnRejectsDoubleReturnOrReturnBeforeBorrowDate() {
        Loan loan = Loan.borrow(standardMember, copy, borrowDate);

        assertThatThrownBy(() -> loan.completeReturn(borrowDate.minusDays(1), standardFineStrategy, ReturnCondition.GOOD))
                .isInstanceOf(BusinessRuleException.class);

        loan.completeReturn(borrowDate.plusDays(2), standardFineStrategy, ReturnCondition.GOOD);

        assertThatThrownBy(() -> loan.completeReturn(borrowDate.plusDays(3), standardFineStrategy, ReturnCondition.GOOD))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void renewExtendsDueDateEvenWhenMemberIsAtMaxBorrowLimit() {
        Loan loan = Loan.borrow(standardMember, copy, borrowDate);
        LocalDate originalDueDate = loan.getDueDate();

        // Simulate member already holding 3/3 active books by confirming validateCanBorrow blocks new borrow,
        // while Loan.renew still succeeds because renewal uses validateCanRenew.
        assertThatThrownBy(() -> standardMember.validateCanBorrow(3, BigDecimal.ZERO, originalDueDate))
                .isInstanceOf(BusinessRuleException.class);

        loan.renew(originalDueDate, BigDecimal.ZERO);

        assertThat(loan.getDueDate()).isEqualTo(originalDueDate.plusDays(Loan.RENEWAL_EXTENSION_DAYS));
        assertThat(loan.getRenewalCount()).isEqualTo(1);
    }

    @Test
    void renewRejectsSecondRenewalOverdueLoanAndIneligibleMember() {
        Loan loan = Loan.borrow(standardMember, copy, borrowDate);
        LocalDate originalDueDate = loan.getDueDate();

        loan.renew(originalDueDate, BigDecimal.ZERO);
        assertThatThrownBy(() -> loan.renew(originalDueDate, BigDecimal.ZERO))
                .isInstanceOf(BusinessRuleException.class);

        BookCopy overdueCopy = new BookCopy(book, "BC-201");
        Loan overdueLoan = Loan.borrow(standardMember, overdueCopy, borrowDate);
        assertThatThrownBy(() -> overdueLoan.renew(overdueLoan.getDueDate().plusDays(1), BigDecimal.ZERO))
                .isInstanceOf(BusinessRuleException.class);

        BookCopy fineBlockedCopy = new BookCopy(book, "BC-202");
        Loan fineBlockedLoan = Loan.borrow(standardMember, fineBlockedCopy, borrowDate);
        assertThatThrownBy(() -> fineBlockedLoan.renew(borrowDate.plusDays(5), new BigDecimal("50001")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void isOverdueAndMarkAsOverdueEnforceDueDateSourceOfTruth() {
        Loan loan = Loan.borrow(standardMember, copy, borrowDate);
        LocalDate dueDate = loan.getDueDate();

        assertThat(loan.isOverdue(dueDate)).isFalse();
        assertThat(loan.isOverdue(dueDate.plusDays(1))).isTrue();

        assertThatThrownBy(() -> loan.markAsOverdue(dueDate))
                .isInstanceOf(BusinessRuleException.class);

        loan.markAsOverdue(dueDate.plusDays(1));
        assertThat(loan.getStatus()).isEqualTo(LoanStatus.OVERDUE);

        assertThatThrownBy(() -> loan.renew(dueDate, BigDecimal.ZERO))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void payFineEnforcesReturnedPositiveAndUnpaidInvariants() {
        Loan loan = Loan.borrow(standardMember, copy, borrowDate);
        Instant now = Instant.parse("2026-12-20T10:00:00Z");

        assertThatThrownBy(() -> loan.payFine(now))
                .isInstanceOf(BusinessRuleException.class);

        BookCopy zeroFineCopy = new BookCopy(book, "BC-300");
        Loan zeroFineLoan = Loan.borrow(standardMember, zeroFineCopy, borrowDate);
        zeroFineLoan.completeReturn(zeroFineLoan.getDueDate(), standardFineStrategy, ReturnCondition.GOOD);
        assertThatThrownBy(() -> zeroFineLoan.payFine(now))
                .isInstanceOf(BusinessRuleException.class);

        loan.completeReturn(loan.getDueDate().plusDays(2), standardFineStrategy, ReturnCondition.GOOD);
        loan.payFine(now);

        assertThat(loan.isFinePaid()).isTrue();
        assertThat(loan.getFinePaidAt()).isEqualTo(now);

        assertThatThrownBy(() -> loan.payFine(now.plusSeconds(60)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
