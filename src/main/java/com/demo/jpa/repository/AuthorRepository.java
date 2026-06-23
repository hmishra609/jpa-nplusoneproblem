package com.demo.jpa.repository;

import com.demo.jpa.entity.Author;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuthorRepository extends JpaRepository<Author, Long> {

    // ========================
    // SOLUTION 1: JOIN FETCH
    // ========================
    /**
     * JOIN FETCH solves the N+1 problem!
     * Instead of 1 + N queries, this produces a SINGLE query with a JOIN.
     *
     * Generated SQL:
     *   SELECT DISTINCT a.*, b.*
     *   FROM authors a
     *   JOIN books b ON a.id = b.author_id
     */
    @Query("SELECT DISTINCT a FROM Author a JOIN FETCH a.books")
    List<Author> findAllWithBooks();

    // ========================
    // SOLUTION 2: @EntityGraph
    // ========================
    /**
     * @EntityGraph is a DECLARATIVE alternative to JOIN FETCH.
     * You don't write JPQL — just tell Spring which associations to load.
     *
     * It produces the same single JOIN query as JOIN FETCH,
     * but uses a LEFT JOIN (so authors with 0 books are also included).
     *
     * Generated SQL:
     *   SELECT a.*, b.*
     *   FROM authors a
     *   LEFT JOIN books b ON a.id = b.author_id
     */
    @EntityGraph(attributePaths = {"books"})
    @Query("SELECT a FROM Author a")
    List<Author> findAllWithBooksEntityGraph();
}
