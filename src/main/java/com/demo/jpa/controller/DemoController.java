package com.demo.jpa.controller;

import com.demo.jpa.dto.AuthorDTO;
import com.demo.jpa.dto.DepartmentDTO;
import com.demo.jpa.entity.Author;
import com.demo.jpa.entity.Book;
import com.demo.jpa.entity.Department;
import com.demo.jpa.entity.Employee;
import com.demo.jpa.repository.AuthorRepository;
import com.demo.jpa.repository.BookRepository;
import com.demo.jpa.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST Controller to demonstrate N+1, Lazy Loading, and Eager Loading.
 *
 * Watch your console logs for SQL queries when hitting each endpoint!
 */
@RestController
@RequestMapping("/api/demo")
@RequiredArgsConstructor
@Slf4j
public class DemoController {

    private final AuthorRepository authorRepository;
    private final BookRepository bookRepository;
    private final DepartmentRepository departmentRepository;

    // =====================================================================
    // 1. N+1 PROBLEM DEMO (LAZY loading causes N+1 when you access children)
    // =====================================================================

    /**
     * GET /api/demo/n-plus-one
     *
     * This demonstrates the N+1 problem:
     *   - 1st query: SELECT * FROM authors            (1 query)
     *   - Then for EACH author, when we access .getBooks():
     *     SELECT * FROM books WHERE author_id = ?     (N queries)
     *
     * Total queries = 1 + N (where N = number of authors)
     *
     * Watch the console! You'll see multiple SELECT statements.
     */
    @GetMapping("/n-plus-one")
    public ResponseEntity<Map<String, Object>> demonstrateNPlusOne() {
        log.info("========== N+1 PROBLEM DEMO ==========");
        log.info("Fetching all authors (this triggers 1 query)...");

        // Query 1: SELECT * FROM authors
        List<Author> authors = authorRepository.findAll();

        log.info("Found {} authors. Now accessing books for each author...", authors.size());
        log.info("Each access to author.getBooks() triggers a SEPARATE SQL query!");

        // Convert to DTOs — this is where N additional queries fire!
        List<AuthorDTO> result = authors.stream().map(author -> {
            AuthorDTO dto = new AuthorDTO();
            dto.id = author.getId();
            dto.name = author.getName();
            dto.email = author.getEmail();

            // THIS LINE triggers a lazy-load query for THIS author's books!
            log.info(">>> Accessing books for author: {} (triggers query #{} of N)",
                    author.getName(), authors.indexOf(author) + 1);

            dto.books = author.getBooks().stream().map(book -> {
                AuthorDTO.BookDTO bookDTO = new AuthorDTO.BookDTO();
                bookDTO.id = book.getId();
                bookDTO.title = book.getTitle();
                bookDTO.isbn = book.getIsbn();
                bookDTO.price = book.getPrice();
                return bookDTO;
            }
            ).toList();

            return dto;
        }).toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("scenario", "N+1 Problem");
        response.put("explanation",
                "1 query for authors + " + authors.size() + " queries for books = " +
                        (1 + authors.size()) + " total queries. Check console logs!");
        response.put("totalQueries", 1 + authors.size());
        response.put("data", result);

        return ResponseEntity.ok(response);
    }

    // =====================================================================
    // 2. JOIN FETCH — Solution to N+1
    // =====================================================================

    /**
     * GET /api/demo/join-fetch
     *
     * This SOLVES the N+1 problem using JOIN FETCH.
     * Only 1 query is executed that JOINs authors with books.
     *
     * Watch the console — you'll see only ONE SELECT with a JOIN!
     */
    @GetMapping("/join-fetch")
    public ResponseEntity<Map<String, Object>> demonstrateJoinFetch() {
        log.info("========== JOIN FETCH (N+1 SOLUTION) ==========");
        log.info("Fetching all authors WITH books in a SINGLE query...");

        // Single query: SELECT a.*, b.* FROM authors a JOIN books b ON a.id = b.author_id
        List<Author> authors = authorRepository.findAllWithBooks();

        List<AuthorDTO> result = authors.stream().map(author -> {
            AuthorDTO dto = new AuthorDTO();
            dto.id = author.getId();
            dto.name = author.getName();
            dto.email = author.getEmail();

            // Books are already loaded! No additional query here.
            dto.books = author.getBooks().stream().map(book -> {
                AuthorDTO.BookDTO bookDTO = new AuthorDTO.BookDTO();
                bookDTO.id = book.getId();
                bookDTO.title = book.getTitle();
                bookDTO.isbn = book.getIsbn();
                bookDTO.price = book.getPrice();
                return bookDTO;
            }).toList();

            return dto;
        }).toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("scenario", "JOIN FETCH (N+1 Solution)");
        response.put("explanation",
                "Only 1 query with JOIN! All " + authors.size() +
                        " authors and their books loaded in a single query. Check console logs!");
        response.put("totalQueries", 1);
        response.put("data", result);

        return ResponseEntity.ok(response);
    }

    // =====================================================================
    // 3. LAZY LOADING DEMO
    // =====================================================================

    /**
     * GET /api/demo/lazy-loading
     *
     * Demonstrates that with LAZY fetch, the related collection
     * is NOT loaded unless explicitly accessed.
     *
     * We fetch authors but DO NOT access their books.
     * Watch the console — only 1 query for authors, NO book queries!
     */
    @GetMapping("/lazy-loading")
    public ResponseEntity<Map<String, Object>> demonstrateLazyLoading() {
        log.info("========== LAZY LOADING DEMO ==========");
        log.info("Fetching all authors WITHOUT accessing their books...");

        // Query: SELECT * FROM authors (books are NOT loaded)
        List<Author> authors = authorRepository.findAll();

        // We intentionally DO NOT access author.getBooks() here
        List<Map<String, Object>> result = authors.stream().map(author -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", author.getId());
            map.put("name", author.getName());
            map.put("email", author.getEmail());
            map.put("booksLoaded", false);
            map.put("note", "Books are NOT loaded yet — they exist as a Hibernate proxy");
            return map;
        }).toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("scenario", "Lazy Loading");
        response.put("explanation",
                "Only 1 query executed! Books are NOT loaded because we didn't access getBooks(). " +
                        "The books field is a Hibernate proxy that will trigger a query ONLY when accessed.");
        response.put("totalQueries", 1);
        response.put("data", result);

        return ResponseEntity.ok(response);
    }

    // =====================================================================
    // 4. EAGER LOADING DEMO
    // =====================================================================

    /**
     * GET /api/demo/eager-loading
     *
     * IMPORTANT: EAGER does NOT mean a single JOIN query!
     *
     * When you call findAll(), Hibernate generates:
     *   - 1 query:  SELECT * FROM departments
     *   - N queries: SELECT * FROM employees WHERE department_id = ?
     *                (one per department, fired IMMEDIATELY)
     *
     * This is STILL N+1! The difference from LAZY is only WHEN it fires:
     *   - LAZY:  N queries fire when YOU call getEmployees() in your code
     *   - EAGER: N queries fire AUTOMATICALLY right after loading departments
     *            (even if you never access employees!)
     *
     * EAGER is actually WORSE — you get N+1 and you can't avoid it.
     * To get a true single JOIN query, use JOIN FETCH or @EntityGraph.
     */
    @GetMapping("/eager-loading")
    public ResponseEntity<Map<String, Object>> demonstrateEagerLoading() {
        log.info("========== EAGER LOADING DEMO ==========");
        log.info("Fetching all departments (employees are EAGERLY loaded)...");
        log.info("WATCH: Even with EAGER, Hibernate fires 1 + N queries (NOT a single JOIN!)");

        // Step 1: SELECT * FROM departments (1 query)
        // Step 2: Hibernate IMMEDIATELY fires N more queries for employees
        //         (one per department) — you have NO control over this!
        List<Department> departments = departmentRepository.findAll();

        log.info("Departments loaded. Employees are ALREADY in memory (N queries already fired).");
        log.info("Accessing dept.getEmployees() below triggers NO additional queries.");

        List<DepartmentDTO> result = departments.stream().map(dept -> {
            DepartmentDTO dto = new DepartmentDTO();
            dto.id = dept.getId();
            dto.name = dept.getName();

            // Employees are already loaded! The N queries already fired above.
            // This line does NOT trigger any SQL.
            dto.employees = dept.getEmployees().stream().map(emp -> {
                DepartmentDTO.EmployeeDTO empDTO = new DepartmentDTO.EmployeeDTO();
                empDTO.id = emp.getId();
                empDTO.name = emp.getName();
                empDTO.role = emp.getRole();
                return empDTO;
            }).toList();

            return dto;
        }).toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("scenario", "Eager Loading");
        response.put("explanation",
                "EAGER does NOT produce a single JOIN! It still fires 1 + " + departments.size() +
                        " = " + (1 + departments.size()) + " queries (N+1). " +
                        "The difference from LAZY: the " + departments.size() +
                        " employee queries fired IMMEDIATELY after loading departments, " +
                        "even before we accessed getEmployees(). " +
                        "This is actually WORSE than LAZY — you can't avoid the extra queries. " +
                        "To get a true single query, use JOIN FETCH (see /api/demo/join-fetch).");
        response.put("totalQueries", 1 + departments.size());
        response.put("lazyVsEager", Map.of(
                "LAZY", "N queries fire WHEN you call getEmployees() — you can choose not to call it",
                "EAGER", "N queries fire IMMEDIATELY — no way to avoid them",
                "JOIN_FETCH", "1 query with JOIN — the real solution to N+1"
        ));
        response.put("data", result);

        return ResponseEntity.ok(response);
    }

    // =====================================================================
    // 5. EAGER @ManyToOne DEMO (Book -> Author)
    // =====================================================================

    /**
     * GET /api/demo/eager-many-to-one
     *
     * @ManyToOne defaults to EAGER. When you load books, the author
     * is automatically loaded with each book.
     */
    @GetMapping("/eager-many-to-one")
    public ResponseEntity<Map<String, Object>> demonstrateEagerManyToOne() {
        log.info("========== EAGER @ManyToOne DEMO ==========");
        log.info("Fetching all books (author is EAGERLY loaded with each book)...");

        List<Book> books = bookRepository.findAll();

        List<Map<String, Object>> result = books.stream().map(book -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", book.getId());
            map.put("title", book.getTitle());
            map.put("isbn", book.getIsbn());
            map.put("price", book.getPrice());
            // Author is already loaded (EAGER)
            map.put("authorName", book.getAuthor().getName());
            map.put("authorEmail", book.getAuthor().getEmail());
            return map;
        }).toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("scenario", "Eager @ManyToOne (Book -> Author)");
        response.put("explanation",
                "@ManyToOne defaults to FetchType.EAGER. Each book's author " +
                        "is loaded immediately — no proxy, no lazy initialization.");
        response.put("data", result);

        return ResponseEntity.ok(response);
    }

    // =====================================================================
    // 6. SOLUTION: @EntityGraph
    // =====================================================================

    /**
     * GET /api/demo/entity-graph
     *
     * @EntityGraph is a DECLARATIVE way to solve N+1.
     * Instead of writing JPQL with JOIN FETCH, you annotate the repository method
     * with @EntityGraph(attributePaths = {"books"}).
     *
     * Spring generates a LEFT JOIN query automatically.
     *
     * Difference from JOIN FETCH:
     *   - JOIN FETCH (INNER JOIN): Authors with 0 books are EXCLUDED
     *   - @EntityGraph (LEFT JOIN): Authors with 0 books are INCLUDED
     */
    @GetMapping("/entity-graph")
    public ResponseEntity<Map<String, Object>> demonstrateEntityGraph() {
        log.info("========== @EntityGraph (N+1 SOLUTION) ==========");
        log.info("Fetching all authors WITH books using @EntityGraph...");

        // Single query with LEFT JOIN
        List<Author> authors = authorRepository.findAllWithBooksEntityGraph();

        List<AuthorDTO> result = authors.stream().map(author -> {
            AuthorDTO dto = new AuthorDTO();
            dto.id = author.getId();
            dto.name = author.getName();
            dto.email = author.getEmail();
            dto.books = author.getBooks().stream().map(book -> {
                AuthorDTO.BookDTO bookDTO = new AuthorDTO.BookDTO();
                bookDTO.id = book.getId();
                bookDTO.title = book.getTitle();
                bookDTO.isbn = book.getIsbn();
                bookDTO.price = book.getPrice();
                return bookDTO;
            }).toList();
            return dto;
        }).toList();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("scenario", "@EntityGraph (N+1 Solution)");
        response.put("explanation",
                "Only 1 query with LEFT JOIN! Similar to JOIN FETCH but declarative. " +
                        "You just add @EntityGraph(attributePaths = {\"books\"}) to the repository method. " +
                        "Unlike JOIN FETCH (INNER JOIN), this uses LEFT JOIN so authors with 0 books are included.");
        response.put("totalQueries", 1);
        response.put("vsJoinFetch", Map.of(
                "JOIN_FETCH", "INNER JOIN — excludes parents with no children",
                "EntityGraph", "LEFT JOIN — includes parents with no children"
        ));
        response.put("data", result);

        return ResponseEntity.ok(response);
    }

    // =====================================================================
    // 7. SOLUTION: @BatchSize
    // =====================================================================

    /**
     * GET /api/demo/batch-size
     *
     * @BatchSize doesn't eliminate N+1 completely, but REDUCES it dramatically.
     *
     * Without @BatchSize (N+1):
     *   SELECT * FROM books WHERE author_id = 1
     *   SELECT * FROM books WHERE author_id = 2
     *   SELECT * FROM books WHERE author_id = 3
     *   SELECT * FROM books WHERE author_id = 4
     *   SELECT * FROM books WHERE author_id = 5
     *   → 5 queries
     *
     * With @BatchSize(size = 5):
     *   SELECT * FROM books WHERE author_id IN (1, 2, 3, 4, 5)
     *   → 1 query!
     *
     * Total = 1 (authors) + ceil(N / batchSize) (books)
     * With 5 authors and batchSize=5 → 1 + 1 = 2 queries total.
     */
    @GetMapping("/batch-size")
    public ResponseEntity<Map<String, Object>> demonstrateBatchSize() {
        log.info("========== @BatchSize (N+1 REDUCTION) ==========");
        log.info("Fetching all authors — @BatchSize(5) is on the books collection.");
        log.info("When we access books, Hibernate will batch the queries using IN clause.");

        // Query 1: SELECT * FROM authors
        List<Author> authors = authorRepository.findAll();

        log.info("Found {} authors. Now accessing books (will use batched IN query)...", authors.size());

        // When we access the first author's books, Hibernate loads books
        // for up to 5 authors in a SINGLE query using WHERE author_id IN (1,2,3,4,5)
        List<AuthorDTO> result = authors.stream().map(author -> {
            AuthorDTO dto = new AuthorDTO();
            dto.id = author.getId();
            dto.name = author.getName();
            dto.email = author.getEmail();

            dto.books = author.getBooks().stream().map(book -> {
                AuthorDTO.BookDTO bookDTO = new AuthorDTO.BookDTO();
                bookDTO.id = book.getId();
                bookDTO.title = book.getTitle();
                bookDTO.isbn = book.getIsbn();
                bookDTO.price = book.getPrice();
                return bookDTO;
            }).toList();

            return dto;
        }).toList();

        int batchSize = 5;
        int batchQueries = (int) Math.ceil((double) authors.size() / batchSize);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("scenario", "@BatchSize (N+1 Reduction)");
        response.put("explanation",
                "Instead of " + authors.size() + " individual queries, @BatchSize(5) batches them " +
                        "using IN clause. Total = 1 (authors) + " + batchQueries +
                        " (batched books) = " + (1 + batchQueries) + " queries. " +
                        "Compare with N+1 which would be " + (1 + authors.size()) + " queries!");
        response.put("totalQueries", 1 + batchQueries);
        response.put("withoutBatchSize", 1 + authors.size());
        response.put("reduction", (authors.size() - batchQueries) + " fewer queries");
        response.put("data", result);

        return ResponseEntity.ok(response);
    }

    // =====================================================================
    // 8. OVERVIEW — Lists all demo endpoints
    // =====================================================================

    @GetMapping
    public ResponseEntity<Map<String, Object>> overview() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("project", "JPA N+1, Lazy & Eager Loading Demo");
        response.put("tip", "Watch the console/terminal SQL logs when hitting each endpoint!");

        Map<String, String> problems = new LinkedHashMap<>();
        problems.put("GET /api/demo/n-plus-one",
                "🐛 N+1 Problem: 1 + N queries (LAZY loading + accessing children)");
        problems.put("GET /api/demo/lazy-loading",
                "💤 Lazy Loading: Books NOT loaded until accessed (1 query)");
        problems.put("GET /api/demo/eager-loading",
                "⚡ Eager Loading: Still N+1! Just fires immediately instead of on access");
        problems.put("GET /api/demo/eager-many-to-one",
                "⚡ Eager @ManyToOne: Author loaded immediately with each Book");

        Map<String, String> solutions = new LinkedHashMap<>();
        solutions.put("GET /api/demo/join-fetch",
                "✅ Solution 1 — JOIN FETCH: Single JPQL query with INNER JOIN");
        solutions.put("GET /api/demo/entity-graph",
                "✅ Solution 2 — @EntityGraph: Declarative LEFT JOIN (no JPQL needed)");
        solutions.put("GET /api/demo/batch-size",
                "✅ Solution 3 — @BatchSize: Reduces N+1 using IN clause batching");

        response.put("problems", problems);
        response.put("solutions", solutions);
        response.put("h2Console", "http://localhost:8080/h2-console (JDBC URL: jdbc:h2:mem:jpa_demo, User: sa)");
        return ResponseEntity.ok(response);
    }
}

