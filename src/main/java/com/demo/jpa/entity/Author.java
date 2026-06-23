package com.demo.jpa.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Cache;
import org.hibernate.annotations.CacheConcurrencyStrategy;
import org.hibernate.annotations.BatchSize;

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
@Cacheable                                          // JPA standard: marks entity as cacheable
@Cache(usage = CacheConcurrencyStrategy.READ_WRITE)  // Hibernate: defines cache strategy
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
    //
    // @BatchSize(size = 5) — SOLUTION 3 for N+1!
    // Instead of N individual queries (one per author), Hibernate batches them:
    //   Without @BatchSize: SELECT * FROM books WHERE author_id = 1
    //                       SELECT * FROM books WHERE author_id = 2
    //                       SELECT * FROM books WHERE author_id = 3
    //                       SELECT * FROM books WHERE author_id = 4
    //                       SELECT * FROM books WHERE author_id = 5
    //                       (5 queries for 5 authors)
    //
    //   With @BatchSize(5): SELECT * FROM books WHERE author_id IN (1, 2, 3, 4, 5)
    //                       (1 query for up to 5 authors!)
    //
    // Total queries = 1 (authors) + ceil(N / batchSize) (books)
    // With 5 authors and batchSize=5 → 1 + 1 = 2 queries total!
    @OneToMany(mappedBy = "author", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @BatchSize(size = 5)
    @Builder.Default
    private List<Book> books = new ArrayList<>();

    // Helper method to maintain bidirectional relationship
    public void addBook(Book book) {
        books.add(book);
        book.setAuthor(this);
    }
}
