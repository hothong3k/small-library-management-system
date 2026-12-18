package com.library.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.library.common.exception.BusinessRuleException;
import com.library.loan.ReturnCondition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookCopyTest {

    private Category category;
    private Book book;
    private BookCopy copy;

    @BeforeEach
    void setUp() {
        category = new Category("Software Engineering", "Clean architecture and OOP books");
        book = new Book(
                "978-0132350884",
                "Clean Code",
                "Robert C. Martin",
                "Prentice Hall",
                2008,
                category
        );
        copy = new BookCopy(book, "BC-001", "Shelf A-1");
    }

    @Test
    void newBookCopyStartsAsAvailable() {
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);
        assertThat(copy.isAvailable()).isTrue();
        assertThat(copy.getBarcode()).isEqualTo("BC-001");
        assertThat(copy.getShelfLocation()).isEqualTo("Shelf A-1");
    }

    @Test
    void markAsBorrowedTransitionsAvailableToBorrowed() {
        copy.markAsBorrowed();

        assertThat(copy.getStatus()).isEqualTo(CopyStatus.BORROWED);
        assertThat(copy.isAvailable()).isFalse();
    }

    @Test
    void markAsBorrowedThrowsWhenCopyIsNotAvailable() {
        copy.markAsBorrowed();

        assertThatThrownBy(copy::markAsBorrowed)
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void markAsBorrowedThrowsWhenCopyIsDamagedOrLost() {
        copy.markAsBorrowed();
        copy.markAsReturned(ReturnCondition.DAMAGED);

        assertThatThrownBy(copy::markAsBorrowed)
                .isInstanceOf(BusinessRuleException.class);

        copy.markAsLost();
        assertThatThrownBy(copy::markAsBorrowed)
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void markAsReturnedUpdatesStatusAccordingToCondition() {
        copy.markAsBorrowed();
        copy.markAsReturned(ReturnCondition.GOOD);
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);

        copy.markAsBorrowed();
        copy.markAsReturned(ReturnCondition.DAMAGED);
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.DAMAGED);

        copy.markAsRepaired();
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.AVAILABLE);

        copy.markAsBorrowed();
        copy.markAsReturned(ReturnCondition.LOST);
        assertThat(copy.getStatus()).isEqualTo(CopyStatus.LOST);
    }

    @Test
    void markAsReturnedThrowsWhenCopyWasNotBorrowed() {
        assertThatThrownBy(() -> copy.markAsReturned(ReturnCondition.GOOD))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void markAsRepairedThrowsWhenCopyIsNotDamaged() {
        assertThatThrownBy(copy::markAsRepaired)
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void markAsLostThrowsWhenAlreadyLost() {
        copy.markAsLost();

        assertThatThrownBy(copy::markAsLost)
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void constructorsRejectBlankOrInvalidCatalogValues() {
        assertThatThrownBy(() -> new Category("   ", "desc"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Book(" ", "Title", "Author", null, 2024, category))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Book("978-1", "Title", "Author", null, -5, category))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BookCopy(book, "   "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
