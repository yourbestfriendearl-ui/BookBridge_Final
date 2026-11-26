package bookbridge.model;

import java.util.Objects;

/** Immutable catalog value; the service replaces it when circulation changes. */
public record LibraryBook(String isbn, String title, String author, BookStatus status) {
    public LibraryBook {
        isbn = key(isbn);
        title = requireText(title, "title");
        author = requireText(author, "author");
        Objects.requireNonNull(status, "status");
    }
    public LibraryBook(String isbn, String title, String author) {
        this(isbn, title, author, BookStatus.AVAILABLE);
    }
    public LibraryBook withStatus(BookStatus next) {
        return new LibraryBook(isbn, title, author, next);
    }
    public static String key(String value) {
        return requireText(requireText(value, "key").replace("-", ""), "normalized key");
    }
    public static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) throw new IllegalArgumentException(field + " cannot be blank.");
        return value.strip();
    }
}
