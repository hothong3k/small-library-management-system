package com.library.book;

import com.library.common.entity.BaseAuditableEntity;
import com.library.common.util.DomainPreconditions;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.Objects;

/**
 * Represents a bibliographic book title in the catalog, distinct from physical {@link BookCopy} items.
 */
@Entity
@Table(
        name = "books",
        indexes = @Index(name = "idx_books_isbn", columnList = "isbn")
)
public class Book extends BaseAuditableEntity {

    @Column(nullable = false, unique = true, length = 20)
    private String isbn;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, length = 255)
    private String author;

    @Column(length = 255)
    private String publisher;

    @Column(name = "publish_year")
    private Integer publishYear;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    protected Book() {
    }

    public Book(
            String isbn,
            String title,
            String author,
            String publisher,
            Integer publishYear,
            Category category) {
        this.isbn = DomainPreconditions.requireNonBlank(isbn, "ISBN");
        applyMetadata(title, author, publisher, publishYear, category);
    }

    public void updateDetails(
            String title,
            String author,
            String publisher,
            Integer publishYear,
            Category category) {
        applyMetadata(title, author, publisher, publishYear, category);
    }

    private void applyMetadata(
            String title,
            String author,
            String publisher,
            Integer publishYear,
            Category category) {
        this.title = DomainPreconditions.requireNonBlank(title, "Book title");
        this.author = DomainPreconditions.requireNonBlank(author, "Book author");
        this.publisher = DomainPreconditions.trimToNull(publisher);
        if (publishYear != null && publishYear <= 0) {
            throw new IllegalArgumentException("Publish year must be positive");
        }
        this.publishYear = publishYear;
        this.category = Objects.requireNonNull(category, "Category must not be null");
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getPublisher() {
        return publisher;
    }

    public Integer getPublishYear() {
        return publishYear;
    }

    public Category getCategory() {
        return category;
    }
}
