package com.demo.jpa.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Book entity — belongs to an Author (ManyToOne).
 *
 * @ManyToOne defaults to FetchType.EAGER, meaning the Author
 * is always loaded when you fetch a Book.
 */
@Entity
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    private String isbn;

    private Double price;

    // DEFAULT fetch type for @ManyToOne is EAGER
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "author_id")
    private Author author;
}
