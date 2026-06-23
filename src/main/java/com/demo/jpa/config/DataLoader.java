package com.demo.jpa.config;

import com.demo.jpa.entity.Author;
import com.demo.jpa.entity.Book;
import com.demo.jpa.entity.Department;
import com.demo.jpa.entity.Employee;
import com.demo.jpa.repository.AuthorRepository;
import com.demo.jpa.repository.DepartmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Seeds the H2 database with sample data on application startup.
 *
 * Creates 5 authors with 3 books each (15 books total)
 * and 3 departments with employees.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataLoader implements CommandLineRunner {

    private final AuthorRepository authorRepository;
    private final DepartmentRepository departmentRepository;

    @Override
    @Transactional
    public void run(String... args) {
        loadAuthorsAndBooks();
        loadDepartmentsAndEmployees();
        log.info("========================================");
        log.info("✅ Sample data loaded successfully!");
        log.info("🚀 Try the endpoints at http://localhost:8080/api/demo");
        log.info("========================================");
    }

    private void loadAuthorsAndBooks() {
        // Author 1
        Author author1 = Author.builder().name("Joshua Bloch").email("jbloch@java.com").build();
        author1.addBook(Book.builder().title("Effective Java").isbn("978-0134685991").price(45.99).build());
        author1.addBook(Book.builder().title("Java Puzzlers").isbn("978-0321336781").price(39.99).build());
        author1.addBook(Book.builder().title("Java Concurrency in Practice").isbn("978-0321349606").price(49.99).build());

        // Author 2
        Author author2 = Author.builder().name("Robert C. Martin").email("uncle.bob@clean.com").build();
        author2.addBook(Book.builder().title("Clean Code").isbn("978-0132350884").price(42.99).build());
        author2.addBook(Book.builder().title("Clean Architecture").isbn("978-0134494166").price(38.99).build());
        author2.addBook(Book.builder().title("The Clean Coder").isbn("978-0137081073").price(35.99).build());

        // Author 3
        Author author3 = Author.builder().name("Martin Fowler").email("fowler@refactoring.com").build();
        author3.addBook(Book.builder().title("Refactoring").isbn("978-0134757599").price(47.99).build());
        author3.addBook(Book.builder().title("Patterns of Enterprise Application Architecture").isbn("978-0321127426").price(54.99).build());
        author3.addBook(Book.builder().title("UML Distilled").isbn("978-0321193681").price(29.99).build());

        // Author 4
        Author author4 = Author.builder().name("Eric Evans").email("eric@ddd.com").build();
        author4.addBook(Book.builder().title("Domain-Driven Design").isbn("978-0321125217").price(59.99).build());
        author4.addBook(Book.builder().title("DDD Reference").isbn("978-1457501197").price(19.99).build());
        author4.addBook(Book.builder().title("DDD Quickly").isbn("978-1411609259").price(24.99).build());

        // Author 5
        Author author5 = Author.builder().name("Gang of Four").email("gof@design-patterns.com").build();
        author5.addBook(Book.builder().title("Design Patterns").isbn("978-0201633610").price(52.99).build());
        author5.addBook(Book.builder().title("Pattern Hatching").isbn("978-0201432930").price(34.99).build());
        author5.addBook(Book.builder().title("Applied Pattern Languages").isbn("978-0521648185").price(44.99).build());

        authorRepository.saveAll(List.of(author1, author2, author3, author4, author5));
        log.info("Loaded 5 authors with 3 books each (15 books total)");
    }

    private void loadDepartmentsAndEmployees() {
        // Engineering
        Department engineering = Department.builder().name("Engineering").build();
        engineering.addEmployee(Employee.builder().name("Alice").role("Senior Developer").build());
        engineering.addEmployee(Employee.builder().name("Bob").role("Tech Lead").build());
        engineering.addEmployee(Employee.builder().name("Charlie").role("Junior Developer").build());
        engineering.addEmployee(Employee.builder().name("Diana").role("DevOps Engineer").build());

        // Product
        Department product = Department.builder().name("Product").build();
        product.addEmployee(Employee.builder().name("Eve").role("Product Manager").build());
        product.addEmployee(Employee.builder().name("Frank").role("UX Designer").build());
        product.addEmployee(Employee.builder().name("Grace").role("Business Analyst").build());

        // Marketing
        Department marketing = Department.builder().name("Marketing").build();
        marketing.addEmployee(Employee.builder().name("Hank").role("Marketing Manager").build());
        marketing.addEmployee(Employee.builder().name("Ivy").role("Content Writer").build());

        departmentRepository.saveAll(List.of(engineering, product, marketing));
        log.info("Loaded 3 departments with employees");
    }
}
