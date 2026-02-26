# Reproducer: LEFT JOIN downgraded to INNER JOIN in DetachedCriteria subqueries (#14485)

**PR:** https://github.com/apache/grails-core/pull/15461

**Grails:** 7.0.7 | **GORM Hibernate:** via grails-data-hibernate5

## Bug Summary

**Issue:** https://github.com/apache/grails-core/issues/14485

When a `DetachedCriteria` with `join('association', JoinType.LEFT)` is used as a subquery
(e.g., inside `'in'('id', subquery.id())`), the LEFT JOIN is silently downgraded to INNER JOIN.
The same `DetachedCriteria` executed directly produces the correct LEFT OUTER JOIN.

### Broken pattern

```groovy
def subquery = Author.where {
    join('books', JoinType.LEFT)
    books {
        or {
            isNull('title')        // Should match authors with NO books via LEFT JOIN
            ilike('title', '%bio%')
        }
    }
}.id()

Author.where { 'in'('id', subquery) }.list()
// Expected: Authors with no books + authors with biography
// Actual:   Only authors with biography (LEFT JOIN became INNER JOIN)
```

### Generated SQL (before fix)

```sql
-- Subquery uses INNER JOIN instead of LEFT JOIN:
SELECT this_.id FROM author this_
WHERE this_.id IN (
    SELECT this_.id FROM author this_
    INNER JOIN book books_alia1_ ON this_.id = books_alia1_.author_id  -- WRONG: should be LEFT
    WHERE (books_alia1_.title IS NULL OR lower(books_alia1_.title) LIKE ?)
)
```

### Root cause

`HibernateCriteriaBuilder.populateHibernateDetachedCriteria()` only copied criteria and projections
from the GORM `DetachedCriteria` to the Hibernate `DetachedCriteria` for subqueries, but ignored
`fetchStrategies` and `joinTypes`. The `HibernateQuery` created for the subquery had no join types
registered, so `getOrCreateAlias()` defaulted to INNER JOIN.

### Fix

Apply `fetchStrategies`/`joinTypes` to the `HibernateQuery` before processing criteria, matching
the pattern used by `DynamicFinder.applyDetachedCriteria()` for main queries.

## How to Reproduce

```bash
./gradlew integrationTest
```

### Expected Result (Unpatched Grails 7.0.7)

- Bug test PASSES by asserting only 1 result (Author C) instead of 2 (Author B + C)
- Direct query test PASSES showing LEFT JOIN works for non-subquery usage

### Project Structure

```
grails-app/
  domain/com/example/
    Author.groovy        - hasMany books
    Book.groovy          - belongsTo author
  services/com/example/
    SubqueryJoinBugService.groovy - Methods demonstrating the bug
  init/com/example/
    BootStrap.groovy     - Seeds 3 authors, 2 books
src/
  integration-test/groovy/com/example/
    SubqueryJoinBugSpec.groovy - Integration tests proving the bug
```
