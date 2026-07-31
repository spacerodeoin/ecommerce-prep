# Session 9 — Stale-While-Revalidate Cache

## Your task

Implement `read` and `onRevalidationError` in
`commerce-core/src/main/kotlin/dev/prep/cache/SwrCache.kt` (`store` is done for you).

The tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.cache.*"
```

## The one idea

Blocking a product page on a network round-trip you didn't need is a worse failure than showing
a slightly old price. **Stale is not wrong.** Stale-while-revalidate encodes that with two TTLs:

- Inside the **soft TTL**: the value is fresh. Serve it, do nothing.
- Between soft and **hard TTL**: the value is stale but usable. Serve it *instantly* AND kick
  off a background refresh. The user sees content in 0 ms; the fresh data swaps in when it
  arrives.
- Past the hard TTL: too old to show — a real miss.

And the failure mode that makes it robust: when the background revalidation *fails*, you keep
serving the last good value (within the hard TTL). A flaky network degrades to slightly-stale,
not to a blank screen.

## Rules the tests encode

1. No entry → `Miss`.
2. `age < soft` → `Hit(value, stale = false)`.
3. `soft <= age < hard` → `Hit(value, stale = true)`.
4. `age >= hard` → `Miss`. (exactly soft = stale; exactly hard = miss)
5. `onRevalidationError`: within hard → `KeepServing`; else `Fail`.

## Hints

- `age = now - entry.storedAtEpochMs`; the three-way `when` on `age` against the two TTLs is
  the whole `read`.
- `onRevalidationError` is the same age check, returning `KeepServing` vs `Fail`.

## When you're green

- A thousand users open the same trending product the instant it goes stale. Your `read`
  returns `stale = true` to all of them — so all thousand fire a revalidation. What did you
  just do to your backend?
- The revalidation returns a body byte-for-byte identical to what you cached. You paid for the
  full transfer. What would have let the server say "nothing changed" cheaply?
- A price is stale by 8 seconds and the user hits "Buy". Is stale-is-fine still true at the
  checkout boundary specifically?

Those first two questions are the **planted model deficiencies** (this session has two, they're
related). `read` returns `stale = true` but the type cannot express that *a revalidation is
already in flight* — so there's no request coalescing / single-flight, and the trending product
thunders your backend. And `CacheEntry` carries no **etag/version**, so a revalidation can't be
conditional (`If-None-Match` → `304`). Name both fields and where they'd live. Ninth time asking.
