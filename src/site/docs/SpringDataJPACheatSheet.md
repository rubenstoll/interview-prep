# Spring Data JPA Interview Cheat Sheet

## Basics and repositories

JPA is the specification, Hibernate is the usual implementation, and Spring Data JPA generates repositories on top of them.

| Interface | Adds |
| --- | --- |
| `Repository` | Marker only |
| `CrudRepository` | `save`, `findById`, `findAll`, `delete`, `count` |
| `PagingAndSortingRepository` | `findAll(Pageable)`, `findAll(Sort)`; no longer extends `CrudRepository` since Data 3.0 |
| `JpaRepository` | Both of the above, plus `flush`, `saveAndFlush`, batch deletes, `getReferenceById` |

```java
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
}
```

- Spring creates a proxy at runtime, backed by `SimpleJpaRepository`.
- `save` calls `persist` for a new entity and `merge` otherwise; use the returned instance.
- `findById` queries now; `getReferenceById` returns a lazy proxy.

## Queries, pagination and projections

Use derived method names for simple queries and `@Query` for anything longer.

```java
List<User> findByLastNameAndActiveTrueOrderByCreatedAtDesc(String lastName);

@Query("select u from User u where u.email like %:domain")
List<User> findByDomain(@Param("domain") String domain);

@Modifying(clearAutomatically = true)
@Transactional
@Query("update User u set u.active = false where u.lastLogin < :cutoff")
int deactivate(@Param("cutoff") Instant cutoff);

Page<UserSummary> findByActiveTrue(Pageable pageable);

interface UserSummary { String getEmail(); }
```

| Need | Option |
| --- | --- |
| Database-specific SQL | `@Query(nativeQuery = true)` |
| Dynamic filters | `Specification` (Criteria API), Query by Example or Querydsl |
| Total count and page number | `Page` (runs an extra count query) |
| Only "is there a next page" | `Slice` |
| Selected columns only | Interface or record (DTO) projection |

- Bulk `@Modifying` queries bypass the persistence context, entity callbacks and cascades.

## Mapping, relationships and fetching

The **N+1 problem** is the most asked topic: one query loads N parents, then N more load their associations.

| Relationship | Default fetch |
| --- | --- |
| `@ManyToOne` | Eager |
| `@OneToOne` | Eager |
| `@OneToMany` | Lazy |
| `@ManyToMany` | Lazy |

```java
@Entity
class Order {
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Item> items = new ArrayList<>();
}

// in OrderRepository
@EntityGraph(attributePaths = "items")
List<Order> findByStatus(Status status);
```

- Fix N+1 with `join fetch`, `@EntityGraph`, `@BatchSize` or a DTO projection.
- Prefer lazy everywhere, including `@ManyToOne(fetch = FetchType.LAZY)`.
- The side without `mappedBy` owns the relationship and writes the foreign key.
- `cascade` propagates operations; `orphanRemoval` deletes children removed from the collection.
- Collection fetch joins with pagination make Hibernate paginate in memory.
- `LazyInitializationException` means lazy data was accessed after the session closed.

## Persistence context, transactions and locking

Inside a transaction, changes to a managed entity are saved automatically on flush (**dirty checking**), without calling `save`.

| Entity state | Meaning |
| --- | --- |
| Transient | New, unknown to JPA |
| Managed | Tracked by the persistence context |
| Detached | Was managed, context closed |
| Removed | Scheduled for deletion |

- The persistence context is the first-level cache; the second-level cache is optional and shared.
- Put `@Transactional` on service methods; repository CRUD methods are already transactional.
- Rollback happens on unchecked exceptions by default; use `rollbackFor` for checked ones.
- Self-invocation skips the proxy, so the annotation has no effect.
- `REQUIRED` (default) joins an existing transaction; `REQUIRES_NEW` suspends it and starts another.
- `readOnly = true` is an optimization hint that lets Hibernate skip dirty checking.
- **Optimistic locking:** a `@Version` field detects conflicting updates.
- **Pessimistic locking:** `@Lock(LockModeType.PESSIMISTIC_WRITE)` locks rows in the database.

### `@Transactional` example

Runnable code is in `ch.toto.interviewprep.tx` (`ClaimService`, `AuditService`).

```java
@Service
public class ClaimService {

    // Unchecked exception: the whole transaction rolls back, nothing is saved.
    @Transactional
    public void saveThenRuntimeException(String ref) {
        repository.save(new ClaimEntity(ref));
        throw new IllegalStateException("boom");
    }

    // Checked exception: commits by default, so the row IS saved.
    @Transactional
    public void saveThenCheckedException(String ref) throws ClaimRejectedException {
        repository.save(new ClaimEntity(ref));
        throw new ClaimRejectedException("rejected");
    }

    // rollbackFor makes the checked exception roll back too.
    @Transactional(rollbackFor = ClaimRejectedException.class)
    public void saveThenCheckedWithRollbackFor(String ref) throws ClaimRejectedException { ... }

    // Self-invocation: this.xxx() bypasses the proxy, so there is no transaction.
    public void selfInvocation(String ref) {
        saveThenRuntimeException(ref);
    }

    // The audit row commits in its own transaction, the claim row rolls back.
    @Transactional
    public void auditThenFail(String ref) {
        repository.save(new ClaimEntity(ref));
        auditService.audit(ref);              // REQUIRES_NEW
        throw new IllegalStateException("boom");
    }
}

@Service
public class AuditService {
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void audit(String reference) { repository.save(new ClaimEntity("AUDIT-" + reference)); }
}
```

| Method | Row saved? | Why |
| --- | --- | --- |
| `saveThenRuntimeException` | No | Unchecked exception rolls back |
| `saveThenCheckedException` | Yes | Checked exceptions commit by default |
| `saveThenCheckedWithRollbackFor` | No | `rollbackFor` overrides the default |
| `selfInvocation` | Yes | No proxy, so no transaction (each `save` commits alone) |
| `auditThenFail` | Audit row only | `REQUIRES_NEW` commits independently |
| `catchInnerFailure` | No | Inner `REQUIRED` marks the shared transaction rollback-only; catching does not undo that |

## Common interview questions

| Question | Short answer |
| --- | --- |
| `persist` vs `merge`? | `persist` makes the instance managed; `merge` copies state into a managed copy |
| `flush` vs commit? | Flush sends SQL; commit makes it permanent |
| Why avoid `GenerationType.IDENTITY` for bulk inserts? | Hibernate cannot batch those inserts |
| What is Open Session in View? | Keeps the context open during rendering; on by default in Boot, often disabled with `spring.jpa.open-in-view=false` |
| How should `equals` and `hashCode` work? | Use a stable business key, or ID with a constant hash; avoid Lombok `@Data` |
| How do you manage schema changes? | Flyway or Liquibase, not `ddl-auto=update` in production |
| How do you see the SQL? | Set `logging.level.org.hibernate.SQL=debug` |
| How do you test repositories? | `@DataJpaTest`, ideally with Testcontainers for the real database |
