package com.demo.jpa.controller;

import com.demo.jpa.entity.Author;
import com.demo.jpa.repository.AuthorRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.Session;
import org.hibernate.stat.Statistics;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Demonstrates L1 (First Level) and L2 (Second Level) Hibernate Cache.
 */
@RestController
@RequestMapping("/api/cache")
@RequiredArgsConstructor
@Slf4j
public class CacheController {

    private final AuthorRepository authorRepository;

    @PersistenceContext
    private EntityManager entityManager;

    // =====================================================================
    // L1 CACHE DEMO (First Level Cache)
    // =====================================================================

    /**
     * GET /api/cache/l1
     *
     * L1 cache = per Session (per EntityManager).
     * Within the SAME transaction/session, calling findById(1) multiple
     * times will only hit the database ONCE (or even zero if L2 has it).
     *
     * Lookup chain: L1 → L2 → Database
     *
     * Since L2 cache is also enabled, the DataLoader may have already
     * warmed the L2 cache. So even the "first" findById in a new session
     * might not hit the DB — it could come from L2!
     */
    @GetMapping("/l1")
    @Transactional(readOnly = true)  // Ensures all 3 calls use the SAME session
    public ResponseEntity<Map<String, Object>> demonstrateL1Cache() {
        log.info("========== L1 CACHE (First Level Cache) ==========");
        log.info("Lookup chain: L1 cache → L2 cache → Database");

        // Get L2 stats to show the full picture
        Session session = entityManager.unwrap(Session.class);
        Statistics stats = session.getSessionFactory().getStatistics();
        long l2HitsBefore = stats.getSecondLevelCacheHitCount();

        // Call 1: L1 is empty (new session). Checks L2 → if L2 has it, no DB!
        log.info(">>> Call 1: findById(1) — L1 MISS → checks L2 → then DB if needed");
        Optional<Author> call1 = authorRepository.findById(1L);

        // Call 2: Same ID, same session — L1 HIT (doesn't even check L2!)
        log.info(">>> Call 2: findById(1) — L1 HIT! Returns immediately");
        Optional<Author> call2 = authorRepository.findById(1L);

        // Call 3: Still same session — L1 HIT again
        log.info(">>> Call 3: findById(1) — L1 HIT! Returns immediately");
        Optional<Author> call3 = authorRepository.findById(1L);

        long l2HitsAfter = stats.getSecondLevelCacheHitCount();
        boolean l2WasUsed = l2HitsAfter > l2HitsBefore;

        // All 3 return the EXACT SAME object (same memory reference!)
        boolean sameObject = call1.isPresent() && call2.isPresent() && call3.isPresent()
                && call1.get() == call2.get()   // == not .equals()!
                && call2.get() == call3.get();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("scenario", "L1 Cache (First Level Cache)");
        response.put("lookupChain", "L1 (Session) → L2 (Shared/EhCache) → Database");
        response.put("explanation", Map.of(
                "what", "L1 cache is a Map<(EntityType, ID) → Entity> inside the Hibernate Session",
                "scope", "Per Session / Per Transaction — dies when transaction ends",
                "enabled", "ALWAYS ON — cannot be disabled",
                "behavior", "findById(1) was called 3 times. Call 2 & 3 always come from L1."
        ));
        response.put("call1Source", l2WasUsed
                ? "L2 CACHE (DataLoader already warmed L2, so even Call 1 skipped DB!)"
                : "DATABASE (L2 cache miss → went to DB → stored in L1 and L2)");
        response.put("call2Source", "L1 CACHE (same session, same ID → instant return)");
        response.put("call3Source", "L1 CACHE (same session, same ID → instant return)");
        response.put("dbQueriesExecuted", l2WasUsed ? 0 : 1);
        response.put("findByIdCalls", 3);
        response.put("sameObjectInMemory", sameObject);
        response.put("l2CacheWasUsedForCall1", l2WasUsed);
        response.put("authorName", call1.map(Author::getName).orElse("not found"));

        return ResponseEntity.ok(response);
    }

    // =====================================================================
    // L1 CACHE — DIFFERENT IDs
    // =====================================================================

    /**
     * GET /api/cache/l1-different-ids
     *
     * L1 cache is keyed by (EntityType + ID).
     * Different IDs = different L1 cache entries.
     *
     * Note: If L2 cache already has these entities (from DataLoader or
     * a previous request like /l1), the "first" call for each ID may
     * come from L2 instead of DB. The L2 → L1 copy still counts as
     * populating L1, so subsequent calls in the same session hit L1.
     */
    @GetMapping("/l1-different-ids")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> demonstrateL1DifferentIds() {
        log.info("========== L1 CACHE — DIFFERENT IDs ==========");

        Session session = entityManager.unwrap(Session.class);
        Statistics stats = session.getSessionFactory().getStatistics();
        long l2HitsBefore = stats.getSecondLevelCacheHitCount();

        // Call 1: ID=1, L1 miss → checks L2 → DB if needed → stored in L1
        log.info(">>> findById(1) — L1 MISS → checks L2 → DB if needed");
        authorRepository.findById(1L);

        // Call 2: ID=2, different ID so L1 miss again → checks L2 → DB if needed
        log.info(">>> findById(2) — L1 MISS (different ID) → checks L2 → DB if needed");
        authorRepository.findById(2L);

        long l2HitsAfterFirstTwo = stats.getSecondLevelCacheHitCount();
        long l2HitsForFirstTwo = l2HitsAfterFirstTwo - l2HitsBefore;

        // Call 3: ID=1 again — L1 HIT (already loaded in Call 1)
        log.info(">>> findById(1) — L1 HIT! (loaded in Call 1, returns same object)");
        authorRepository.findById(1L);

        // Call 4: ID=2 again — L1 HIT (already loaded in Call 2)
        log.info(">>> findById(2) — L1 HIT! (loaded in Call 2, returns same object)");
        authorRepository.findById(2L);

        long l2HitsAfterAll = stats.getSecondLevelCacheHitCount();
        // Calls 3 & 4 should NOT increase L2 hits — they come from L1 directly
        long l2HitsForLastTwo = l2HitsAfterAll - l2HitsAfterFirstTwo;

        String firstTwoSource = l2HitsForFirstTwo > 0
                ? "L2 CACHE (" + l2HitsForFirstTwo + " L2 hits — entities were already cached)"
                : "DATABASE (L2 miss → hit DB → stored in L1 + L2)";

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("scenario", "L1 Cache — Different IDs");
        response.put("lookupChain", "L1 (Session) → L2 (Shared) → Database");
        response.put("call1_findById1", "L1 MISS → " + firstTwoSource);
        response.put("call2_findById2", "L1 MISS → " + firstTwoSource);
        response.put("call3_findById1_again", "L1 HIT! (no L2 check, no DB)");
        response.put("call4_findById2_again", "L1 HIT! (no L2 check, no DB)");
        response.put("findByIdCalls", 4);
        response.put("l2HitsForCalls1and2", l2HitsForFirstTwo);
        response.put("l2HitsForCalls3and4", l2HitsForLastTwo);
        response.put("keyTakeaway",
                "Calls 3 & 4 had " + l2HitsForLastTwo + " L2 hits — proving they came from L1 directly. " +
                "L1 short-circuits the entire chain once an entity is loaded in the session.");

        return ResponseEntity.ok(response);
    }

    // =====================================================================
    // L2 CACHE DEMO (Second Level Cache)
    // =====================================================================

    /**
     * GET /api/cache/l2
     *
     * L2 cache = shared across ALL sessions.
     *
     * Call this endpoint TWICE:
     *   - 1st call: L2 cache is cold → hits database
     *   - 2nd call: L2 cache has the data → NO database query!
     *
     * Each HTTP request gets a NEW session, so L1 cache is gone.
     * But L2 cache survives across requests!
     */
    @GetMapping("/l2")
    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, Object>> demonstrateL2Cache() {
        log.info("========== L2 CACHE (Second Level Cache) ==========");

        // Get Hibernate statistics
        Session session = entityManager.unwrap(Session.class);
        Statistics stats = session.getSessionFactory().getStatistics();

        long hitsBefore = stats.getSecondLevelCacheHitCount();
        long missesBefore = stats.getSecondLevelCacheMissCount();
        long putsBefore = stats.getSecondLevelCachePutCount();

        log.info("L2 Cache stats BEFORE: hits={}, misses={}, puts={}",
                hitsBefore, missesBefore, putsBefore);

        // This findById will:
        //   1st request: MISS L2 cache → hit DB → PUT result in L2 cache
        //   2nd request: HIT L2 cache → no DB query!
        log.info(">>> Calling findById(1)...");
        Optional<Author> author = authorRepository.findById(1L);

        // Also try findById(2)
        log.info(">>> Calling findById(2)...");
        Optional<Author> author2 = authorRepository.findById(2L);

        long hitsAfter = stats.getSecondLevelCacheHitCount();
        long missesAfter = stats.getSecondLevelCacheMissCount();
        long putsAfter = stats.getSecondLevelCachePutCount();

        log.info("L2 Cache stats AFTER: hits={}, misses={}, puts={}",
                hitsAfter, missesAfter, putsAfter);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("scenario", "L2 Cache (Second Level Cache)");
        response.put("instruction", "Call this endpoint TWICE and compare the stats!");
        response.put("explanation", Map.of(
                "what", "L2 cache stores entities across ALL sessions/transactions",
                "scope", "Application-wide (SessionFactory level) — survives across HTTP requests",
                "enabled", "Must be explicitly enabled with @Cacheable on entity + config in properties",
                "provider", "EhCache 3 (via JCache/JSR-107)"
        ));
        response.put("l2CacheStats", Map.of(
                "hits", hitsAfter,
                "misses", missesAfter,
                "puts", putsAfter
        ));
        response.put("hint", hitsAfter > hitsBefore
                ? "✅ L2 CACHE HIT! Data came from cache, NOT from database!"
                : "📥 L2 cache MISS — data loaded from DB and stored in cache. Call again to see HIT!");

        return ResponseEntity.ok(response);
    }

    // =====================================================================
    // L1 vs L2 COMPARISON
    // =====================================================================

    @GetMapping
    public ResponseEntity<Map<String, Object>> overview() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("title", "Hibernate Cache Demo");

        Map<String, Object> l1 = new LinkedHashMap<>();
        l1.put("endpoint", "GET /api/cache/l1");
        l1.put("description", "L1 cache: same findById called 3x, only 1 SQL query");
        l1.put("scope", "Per Session (per transaction)");
        l1.put("enabled", "Always ON");

        Map<String, Object> l1diff = new LinkedHashMap<>();
        l1diff.put("endpoint", "GET /api/cache/l1-different-ids");
        l1diff.put("description", "L1 cache with different IDs: shows cache key = EntityType + ID");

        Map<String, Object> l2 = new LinkedHashMap<>();
        l2.put("endpoint", "GET /api/cache/l2");
        l2.put("description", "L2 cache: call TWICE — 1st hits DB, 2nd hits cache");
        l2.put("scope", "Application-wide (across all sessions)");
        l2.put("enabled", "Must be configured");

        response.put("demos", Map.of("L1_Cache", l1, "L1_Different_IDs", l1diff, "L2_Cache", l2));
        return ResponseEntity.ok(response);
    }
}
