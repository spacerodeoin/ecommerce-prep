# Session 2 — Search + Filters with Flow Combine

## Your task

Implement `SearchController.state(): Flow<SearchState>` in
`commerce-core/src/main/kotlin/dev/prep/search/SearchController.kt`.

The tests are red. They run on **virtual time** (`runTest` + Turbine), so debounce and
cancellation are deterministic — no `Thread.sleep`, no flakiness.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.search.*"
```

## The one idea

This is the only session that uses real coroutine `Flow`, because the whole point is the
pipeline. Three inputs — query text, filters, sort — become one stream of results, and the
hard parts are all about time:

- **Debounce** the input so a burst of keystrokes is one search, not one per character.
- **`flatMapLatest`** so when the input changes mid-search, the in-flight search is *cancelled*
  and the new one wins. A result for "sh" must never land after the user has typed "shoes".
- **`distinctUntilChanged`** so re-emitting an identical input doesn't re-hit the network.
- **A blank input is `Idle`**, not an empty search — and a set filter with blank text *is* a
  search ("show me all Nike").

The intended shape:

```kotlin
combine(query, filters, sort) { q, f, s -> SearchQuery(q, f, s) }
    .debounce(debounceMs)
    .distinctUntilChanged()
    .flatMapLatest { q ->
        if (q.isBlank) flowOf(SearchState.Idle)
        else flow {
            emit(SearchState.Loading(q))
            runCatching { engine.search(q) }
                .fold(
                    onSuccess = { emit(if (it.isEmpty()) SearchState.Empty(q) else SearchState.Success(q, it)) },
                    onFailure = { emit(SearchState.Error(q, it.message ?: "error")) },
                )
        }
    }
```

## Rules the tests encode

1. Blank input → `Idle`, no network call.
2. Non-blank → `Loading` then `Success` / `Empty` / `Error`.
3. A keystroke burst within `debounceMs` → exactly one search (the last).
4. A filter or sort change re-searches, even with blank text.
5. Every emitted state carries the `SearchQuery` it is for.

## Hints

- The opt-ins are already on `state()` (`FlowPreview` for `debounce`, `ExperimentalCoroutinesApi`
  for `flatMapLatest`).
- `combine` over three `StateFlow`s emits an initial value immediately — that's what produces
  the first `Idle`.
- Wrap the search in `runCatching` so a thrown engine error becomes an `Error` state instead of
  cancelling the whole flow.

## When you're green

- `flatMapLatest` cancels the *coroutine*, but your `engine.search` fires an HTTP request that
  the server still processes. Does cancellation actually save that work? What would?
- The user searches "shoes", clears the box, and searches "shoes" again. A slow result from
  the first search arrives during the second. Your `flatMapLatest` cancelled the first — but
  what if results came from a shared cache flow that *can't* be cancelled?
- Debounce adds 300 ms of latency to every search. When is that the wrong default, and what's
  the alternative for a fast typist vs a slow network?

That second question is the **planted model deficiency**. `SearchState` carries the
`SearchQuery` so you can *see* staleness, but two identical queries ("shoes" then "shoes") are
indistinguishable — there is no generation token to *structurally* drop a stale result if it
arrives outside `flatMapLatest`'s cancellation. Name what you'd add to make staleness
detectable by data, not just by operator. Second time asking.
