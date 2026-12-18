package com.library.book;

import com.library.common.entity.BaseAuditableEntity;
import com.library.common.util.DomainPreconditions;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Represents a book classification category in the library catalog.
 */
@Entity
@Table(name = "categories")
public class Category extends BaseAuditableEntity {

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    protected Category() {
    }

    public Category(String name, String description) {
        this.name = DomainPreconditions.requireNonBlank(name, "Category name");
        this.description = DomainPreconditions.trimToNull(description);
    }

    public void updateDetails(String name, String description) {
        this.name = DomainPreconditions.requireNonBlank(name, "Category name");
        this.description = DomainPreconditions.trimToNull(description);
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }
}
