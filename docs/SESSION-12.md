# Session 12 — Feed Ranking / Dedup / Diversity

## Your task

Implement `FeedRanker.rank(candidates, maxStreak): List<Candidate>` in
`commerce-core/src/main/kotlin/dev/prep/feed/FeedRanker.kt`.

The tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.feed.*"
```

## The one idea

A "For You" feed is three cheap-sounding rules that fight each other:

- **Rank** by score, descending.
- **Dedup** by product — the same item surfaced by two candidate sources appears once.
- **Diversify** — no one seller may dominate a run, or the feed looks like a single shop
  (and on a marketplace like Meesho, that's a fairness and engagement problem).

The subtlety is doing all three *stably*: identical inputs must produce an identical feed, or
the list reshuffles under the user's thumb on every recomposition. That means a stable sort
(ties keep input order) and a deterministic, greedy diversity pass — pull the next
different-seller candidate forward to break a run, and if nothing else is left, emit the streak
rather than looping or dropping.

## Rules the tests encode

1. Sort by score descending; equal scores keep input order.
2. Dedup by id, keeping the higher-scored occurrence.
3. No more than `maxStreak` from one seller in a row (greedy break).
4. An unavoidable streak is emitted; nothing is dropped, nothing loops.
5. The same input always yields the same output.

## Hints

- `sortedByDescending { score }` is stable in Kotlin; then `distinctBy { id }` keeps the first
  (highest) occurrence.
- Diversity is a greedy build: from the remaining candidates, pick the first whose seller
  wouldn't extend the tail beyond `maxStreak`; if none qualifies, take the first remaining.

## When you're green

- The user pulls to refresh and sees almost the same top ten. Your ranker is stable and the
  scores barely moved — so it *should* look the same. Is "stable" what they want on a refresh,
  or the opposite?
- Diversity by seller looks great, but now three near-identical red kurtas from three sellers
  sit in a row. Did you diversify the thing that mattered?
- Your greedy break is O(n²). At 500 candidates per feed page, when does that bite?

That first question is the **planted model deficiency**. `Candidate` carries a score but no
signal for **what the user already saw** — there's no seen/impression input (the very thing
session 11 produces), so the ranker cannot downrank already-shown items and a refresh
re-serves them. Name the input you'd add to `rank` and how it changes the score. Twelfth time
asking.
