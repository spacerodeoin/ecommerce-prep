# Session 1 — Paging State Machine

## Your task

Implement `PagingReducer.reduce(state, event): PagingResult` in
`commerce-core/src/main/kotlin/dev/prep/paging/PagingReducer.kt`.

18 tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.paging.*"
```

## Read the model first

This is the core of Paging 3, stripped to a pure reducer. `Model.kt` encodes decisions I made
deliberately:

1. **Three independent load directions.** `refresh`, `append`, `prepend` each have their own
   `LoadState`. A failed append shows a retry footer; a failed refresh shows a blank-screen
   retry. Collapsing them into one status is the bug.
2. **`LoadState` is three-way** — `NotLoading(endOfPaginationReached)` / `Loading` / `Error`.
   And `NotLoading(false)` ("idle, more may exist") is not `NotLoading(true)` ("idle, that's
   all").
3. **`isEmpty` is computed, and it is conservative.** A list is empty only once refresh has
   *finished* and reported no next page. Before that it is unloaded. Rendering "No results"
   over an unloaded list is the single most common paging bug.

## Rules the tests encode

1. `LoadMore` / `LoadBefore` request a page only when that direction is idle, has more, and no
   refresh is in flight — otherwise a no-op (never a duplicate request).
2. A direction at `endOfPaginationReached` never requests again.
3. `PageLoaded(APPEND/PREPEND)` merges and **de-dups by id** across the page boundary.
4. `PageLoaded(REFRESH)` replaces the list and resets the append/prepend states.
5. A failure sets that direction to `Error`; only `Retry` re-requests it, and a **refresh
   error must not clear the loaded items**.
6. `endOfPaginationReached` is exactly "the key for that direction came back null".

## Hints

- Structure `reduce` as a `when (event)`, and inside `LoadMore`/`LoadBefore` a guard chain:
  already loading → ended → errored → refresh-in-flight → no key → else request.
- De-dup on append is "keep existing, then append only ids not already present"; prepend is
  the mirror.
- The effect list is empty for every no-op. That emptiness is load-bearing — a stray
  `LoadPage` on an already-loading direction is a duplicate network call.

## When you're green

- The list re-sorts server-side (price low→high) while the user is on page 4. They pull to
  refresh. What happens to their scroll position, and what *should*?
- You store `nextKey` as an `Int`. The backend switches to opaque cursor tokens next quarter.
  What in your model changes, and what doesn't?
- 10,000 results, 40 loaded. The user drags the scrollbar to the middle. What can your list
  render there right now?

That last question is the **planted model deficiency**. `PagingState.items` is a dense
`List<Item>` — it cannot represent "we know the total is 10,000, we've loaded 40, the other
9,960 are placeholders." Real Paging 3 carries those as null placeholders + a count. Name what
you'd add to the type so a scrollbar or jump-to-index can work. First time asking — it becomes
a habit.
