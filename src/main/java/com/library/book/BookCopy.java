package com.library.book;

import com.library.common.entity.BaseAuditableEntity;
import com.library.common.exception.BusinessRuleException;
import com.library.common.util.DomainPreconditions;
import com.library.loan.ReturnCondition;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.Objects;

/**
 * Rich domain entity representing a physical copy of a {@link Book} tracked by barcode.
 */
@Entity
@Table(
        name = "book_copies",
        indexes = @Index(name = "idx_book_copies_barcode", columnList = "barcode")
)
public class BookCopy extends BaseAuditableEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(nullable = false, unique = true, length = 50)
    private String barcode;

    @Column(name = "shelf_location", length = 100)
    private String shelfLocation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CopyStatus status = CopyStatus.AVAILABLE;

    @Version
    private Long version;

    protected BookCopy() {
    }

    public BookCopy(Book book, String barcode) {
        this(book, barcode, null);
    }

    public BookCopy(Book book, String barcode, String shelfLocation) {
        this.book = Objects.requireNonNull(book, "Book must not be null");
        this.barcode = DomainPreconditions.requireNonBlank(barcode, "Barcode");
        this.shelfLocation = DomainPreconditions.trimToNull(shelfLocation);
        this.status = CopyStatus.AVAILABLE;
    }

    public boolean isAvailable() {
        return this.status == CopyStatus.AVAILABLE;
    }

    /**
     * Marks this physical copy as borrowed. Only {@link CopyStatus#AVAILABLE} copies can be loaned.
     */
    public void markAsBorrowed() {
        if (this.status != CopyStatus.AVAILABLE) {
            throw new BusinessRuleException(
                    "Bản sao mã " + barcode + " hiện không sẵn sàng để mượn (trạng thái: " + status + ")"
            );
        }
        this.status = CopyStatus.BORROWED;
    }

    /**
     * Updates the copy status upon return based on its inspected {@link ReturnCondition}.
     */
    public void markAsReturned(ReturnCondition condition) {
        Objects.requireNonNull(condition, "ReturnCondition must not be null");
        if (this.status != CopyStatus.BORROWED) {
            throw new BusinessRuleException(
                    "Không thể trả bản sao mã " + barcode + " vì hiện không ở trạng thái đang mượn"
            );
        }
        this.status = condition.toCopyStatus();
    }

    /**
     * Marks this copy as lost outside or during circulation unless it is already lost.
     */
    public void markAsLost() {
        if (this.status == CopyStatus.LOST) {
            throw new BusinessRuleException("Bản sao mã " + barcode + " đã được đánh dấu mất trước đó");
        }
        this.status = CopyStatus.LOST;
    }

    /**
     * Restores a {@link CopyStatus#DAMAGED} copy back to {@link CopyStatus#AVAILABLE} after repair.
     */
    public void markAsRepaired() {
        if (this.status != CopyStatus.DAMAGED) {
            throw new BusinessRuleException(
                    "Chỉ có thể khôi phục bản sao đang ở trạng thái hư hỏng (trạng thái hiện tại: " + status + ")"
            );
        }
        this.status = CopyStatus.AVAILABLE;
    }

    public void relocate(String newShelfLocation) {
        this.shelfLocation = DomainPreconditions.trimToNull(newShelfLocation);
    }

    public Book getBook() {
        return book;
    }

    public String getBarcode() {
        return barcode;
    }

    public String getShelfLocation() {
        return shelfLocation;
    }

    public CopyStatus getStatus() {
        return status;
    }

    public Long getVersion() {
        return version;
    }
}
