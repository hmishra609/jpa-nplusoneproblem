package com.demo.jpa.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Author entity — has a ONE-TO-MANY relationship with Book.
 *
 * By default, @OneToMany uses FetchType.LAZY.
 * This means books are NOT loaded when you fetch an Author.
 * They are loaded only when you ACCESS author.getBooks().
 *
 * This is where the N+1 problem can occur:
 *   1 query to load all Authors
 *   + N queries (one per Author) to load each Author's books
 */
@Entity
@Table(name = "authors")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Author {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String email;

    // DEFAULT fetch type for @OneToMany is LAZY
    @OneToMany(mappedBy = "author", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Book> books = new ArrayList<>();

    // Helper method to maintain bidirectional relationship
    public void addBook(Book book) {
        books.add(book);
        book.setAuthor(this);
    }
}
