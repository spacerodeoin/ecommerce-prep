# Session 11 — Impression / Analytics Tracking

## Your task

Implement `ImpressionTracker.reduce(...)` and `batch(...)` in
`commerce-core/src/main/kotlin/dev/prep/impression/ImpressionTracker.kt`.

The tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.impression.*"
```

## The one idea

Impressions drive ad revenue and ranking, so both over- and under-counting cost real money. A
product scrolled past in a blur is not an impression; the same product counted twice is fraud.
The rule the industry settled on: **≥ 50% of the pixels visible for ≥ 1 continuous second**,
counted **once**.

As a pure machine over visibility frames:
- A frame at/above the threshold starts a dwell clock (or continues one).
- A frame that's stayed above the threshold for `DWELL_MS` fires the impression — once.
- A frame below the threshold resets the clock (it scrolled away).
- A `logged` set dedups: an item already counted this session never counts again.

`batch` is the trivial downstream piece — chunk the confirmed impressions into upload-sized
groups (in the real pipeline, behind a debounced flush like session 2's).

## Rules the tests encode

1. Below threshold → never logs.
2. At/above threshold for `< DWELL_MS` → not yet; for `>= DWELL_MS` → one `LogImpression`.
3. Dropping below the threshold resets the dwell.
4. At most one impression per item per session.
5. `batch` chunks by size; empty in → empty out.

## Hints

- `dwelling` maps an item to when it crossed the threshold; a frame `>= DWELL_MS` after that
  fires and moves the item to `logged`.
- Check `logged` first — a logged item ignores every later frame.
- `batch` is `impressions.chunked(size)`.

## When you're green

- A 50%-for-1s impression and a 100%-for-10s impression both count as exactly one. For an ad
  slot billed on attention, is that the right resolution?
- The user backgrounds the app and comes back; is that the same session? Your dedup set says
  yes forever. When should it reset?
- Ten thousand impressions buffered, the app is killed before the flush. Are they gone? (They
  are. Should they be?)

The **planted model deficiency** is in that second question. Dedup is a bare `Set<ItemId>` with
no **session identity** — so an item viewed in two genuinely separate sessions logs once
(undercount), and the set can never reset correctly. Name what the dedup key needs to include.
Eleventh time asking.
