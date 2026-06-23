# JPA Deep Dive — N+1, Fetch Strategies & Caching

A Spring Boot demo project to understand JPA/Hibernate behaviors through runnable REST endpoints.
Each endpoint is designed to demonstrate a specific concept — **watch the SQL logs in your console** to see exactly what Hibernate does.

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Framework | Spring Boot 3.5 |
| ORM | Hibernate / Spring Data JPA |
| Database | H2 (in-memory) |
| L2 Cache | EhCache 3 (via JCache / JSR-107) |
| Java | 21 |

## Getting Started

```bash
# Clone and run
./mvnw spring-boot:run

# Or on Windows
mvnw.cmd spring-boot:run
```

The app starts on **http://localhost:8081** with SQL logging enabled.

### H2 Console

Browse the in-memory database at **http://localhost:8081/h2-console**

| Setting | Value |
|---------|-------|
| JDBC URL | `jdbc:h2:mem:jpa_demo` |
| Username | `sa` |
| Password | *(empty)* |

## Data Model

```
Author (1) ──── (*) Book         @OneToMany LAZY + @BatchSize(5)
Department (1) ──── (*) Employee  @OneToMany EAGER
```

5 authors with 3 books each (15 books) and 3 departments with employees are seeded on startup.

## Endpoints

### Overview

```
GET http://localhost:8081/api/demo       → N+1 & fetch strategy endpoints
GET http://localhost:8081/api/cache      → Cache demo endpoints
```

---

### N+1 Problem & Fetch Strategies

| Endpoint | Concept | Queries |
|----------|---------|---------|
| `GET /api/demo/n-plus-one` | 🐛 **N+1 Problem** — LAZY loading + accessing children | 1 + N |
| `GET /api/demo/lazy-loading` | 💤 **Lazy Loading** — children NOT loaded (no getter call) | 1 |
| `GET /api/demo/eager-loading` | ⚡ **Eager Loading** — still N+1, fires immediately | 1 + N |
| `GET /api/demo/eager-many-to-one` | ⚡ **Eager @ManyToOne** — author loaded with each book | varies |

### N+1 Solutions

| Endpoint | Solution | Queries |
|----------|----------|---------|
| `GET /api/demo/join-fetch` | ✅ **JOIN FETCH** — JPQL with INNER JOIN | **1** |
| `GET /api/demo/entity-graph` | ✅ **@EntityGraph** — declarative LEFT JOIN | **1** |
| `GET /api/demo/batch-size` | ✅ **@BatchSize** — IN clause batching | 1 + ⌈N/5⌉ |

### Caching

| Endpoint | Concept | How to Test |
|----------|---------|-------------|
| `GET /api/cache/l1` | 🧠 **L1 Cache** — same ID 3x in one transaction | Check console for SQL count |
| `GET /api/cache/l1-different-ids` | 🧠 **L1 with different IDs** — proves cache key = Type + ID | Check L2 hit stats in response |
| `GET /api/cache/l2` | 🧠 **L2 Cache** — shared across sessions | **Call twice** — 1st hits DB, 2nd hits cache |

---

## Key Concepts

### LAZY vs EAGER

| | LAZY | EAGER |
|---|------|-------|
| When children load | When you call the getter | Immediately after parent query |
| Can avoid extra queries? | ✅ Yes — don't call getter | ❌ No — always fires |
| Still N+1? | Only if you access children | **Always** |

> ⚠️ **EAGER on @OneToMany still causes N+1.** It does NOT produce a JOIN — it just fires the N child queries automatically.

### N+1 Solutions Comparison

| | JOIN FETCH | @EntityGraph | @BatchSize |
|--|-----------|-------------|-----------|
| Queries | 1 | 1 | 1 + ⌈N/batch⌉ |
| Join type | INNER JOIN | LEFT JOIN | No JOIN (IN clause) |
| Defined at | Repository (JPQL) | Repository (annotation) | Entity (field) |
| Parents with 0 children | ❌ Excluded | ✅ Included | ✅ Included |

### L1 vs L2 Cache

| | L1 Cache | L2 Cache |
|--|---------|---------|
| Scope | Per session/transaction | Application-wide |
| Enabled | Always ON | Must be configured |
| Survives across requests? | ❌ No | ✅ Yes |
| Cache key | (EntityType, ID) | (EntityType, ID) |
| Works with | `findById()` | `findById()` only (not JPQL) |

### Cache Lookup Chain

```
findById(1) → L1 Cache → L2 Cache → Database
                 ↓ hit       ↓ hit       ↓
              return     copy to L1   store in L1 + L2
                         return      return
```

## Project Structure

```
src/main/java/com/demo/jpa/
├── config/
│   └── DataLoader.java          # Seeds sample data on startup
├── controller/
│   ├── DemoController.java      # N+1, lazy, eager, solutions
│   └── CacheController.java     # L1 and L2 cache demos
├── dto/
│   ├── AuthorDTO.java           # Prevents Jackson infinite recursion
│   └── DepartmentDTO.java
├── entity/
│   ├── Author.java              # @OneToMany LAZY + @BatchSize + @Cacheable
│   ├── Book.java                # @ManyToOne EAGER
│   ├── Department.java          # @OneToMany EAGER
│   └── Employee.java            # @ManyToOne LAZY
└── repository/
    ├── AuthorRepository.java    # JOIN FETCH + @EntityGraph methods
    ├── BookRepository.java
    └── DepartmentRepository.java
```
