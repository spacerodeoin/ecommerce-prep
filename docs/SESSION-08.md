# Session 8 — List Diffing (DiffUtil-style)

## Your task

Implement `ListDiffer.computeDiff(old, new): DiffResult` in
`commerce-core/src/main/kotlin/dev/prep/diff/ListDiffer.kt`.

The tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.diff.*"
```

## The one idea

`notifyDataSetChanged()` is the lazy answer, and it destroys every row's identity — scroll
position, expand state, running animation, image already decoded. The real answer is a minimal
diff keyed on **stable id**, and the whole craft is separating two things people conflate:

- **Identity** is the `id`. Same id across old and new = the same product = the same row.
- **Content** is the payload. Same id, different content = a *change* (rebind in place), not a
  remove-and-reinsert.

Get that wrong and a price update on a product makes the row flash out and back in; a reorder
of the feed deletes and recreates every card. Get it right and only what actually changed
animates.

## Rules the tests encode

1. Id in old-not-new → `removed`; id in new-not-old → `inserted` at its new index.
2. Same id, different content → `changed` (never remove + insert).
3. Different id in the same slot → identity change → remove + insert (never `changed`).
4. Common ids whose *relative order* changed → `moved`, via the longest common subsequence:
   items not on the LCS are the ones that moved.
5. A shift caused purely by a neighbouring insert/remove is **not** a move.

## Hints

- Compute `removed`, `inserted`, and `changed` first by set membership on ids.
- For moves, take the common ids in old order and in new order; find the LCS of that
  permutation; every common id *not* on the LCS is a `Move(id, oldIndex, newIndex)`.
- The `removed`-shift test is why you diff the *common subsequence*, not raw indices.

## When you're green

- A product both moved (feed re-ranked) and changed (went on sale) in one refresh. Your diff
  emits a `Move` and a `Change` for it. In what order must the consumer apply them, and does
  your result say?
- The content is an opaque `String`. Only the price changed, but your `Change` says "rebind the
  whole card" — re-decoding the image. What would let you rebind just the price?
- 500 items, the backend re-sorts by relevance every refresh. How expensive is your LCS, and
  when would you cap it?

That second question is the **planted model deficiency**. `Change` carries the whole new
`content` with no notion of *what* changed — DiffUtil's payload. The consumer can only do a
full rebind, never a partial one. Name what you'd add to `Change` so a price-only update
rebinds only the price. Eighth time asking.
