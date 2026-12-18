package com.library.book;

/**
 * Represents the physical availability and lifecycle status of a {@link BookCopy}.
 */
public enum CopyStatus {
    AVAILABLE,
    BORROWED,
    DAMAGED,
    LOST
}
