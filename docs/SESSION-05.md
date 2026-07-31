# Session 5 — Inventory / Stock & Reservation

## Your task

Implement `InventoryReducer.reduce(state, event): StockState` in
`commerce-core/src/main/kotlin/dev/prep/inventory/InventoryReducer.kt`.

The tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.inventory.*"
```

## The one idea

Two distinctions the type is built to protect, and both are the same shape as the rest of the
track — refusing to collapse "I don't know" and "reserved" into a false certainty:

**Unknown is not out of stock.** A failed stock fetch tells you nothing about the warehouse.
Render "out of stock" over an `Unknown` and you've killed a sale for a product that's sitting
right there. `FetchFailed` must never produce `OutOfStock` — from `Unknown` it stays unknown,
from a known count it keeps the (stale) count.

**Reserved is not sold.** When the user adds the last unit, you reserve it — subtract it from
what others can buy — but it is not *gone*. It comes back if the reservation expires or is
released, and it only truly leaves inventory when a `Purchase` consumes it. This is what stops
an oversell (two carts holding "the last one") without permanently locking stock behind
abandoned carts.

## Rules the tests encode

1. `FetchFailed` never → `OutOfStock`. `StockFetched(0)` → `OutOfStock`, `> 0` → `Available`.
2. `Reserve` succeeds only if the available count covers it; otherwise unchanged. No reserving
   from `Unknown` or `OutOfStock`.
3. `ReleaseReservation` and an *expired* `ReservationExpired` return the units; a not-yet-
   expired tick is unchanged.
4. `Purchase` consumes reserved units; the remainder stays reserved, or falls to
   `Available`/`OutOfStock`.

## Hints

- `Reserve` from `Available(count)`: guard `qty <= count`, then `Reserved(count - qty, qty,
  atEpochMs + ttlMs)`.
- Expiry and release both fold `mine` back into `available` and re-derive `Available` vs
  `OutOfStock`.
- Keep `Unknown` sticky under failure — it's the whole headline.

## When you're green

- Two devices reserve "the last one" in the same 50 ms. Your reducer runs on each independently.
  What actually prevents the oversell — the client, or something you haven't modelled?
- A reservation expired while the app was killed. On restart you refetch stock. Walk me from
  the killed reservation to a correct count without double-releasing.
- Meesho lists the same SKU from three sellers. Your `count` is a single `Int`. Now what?

That last question is the **planted model deficiency** — and there's a second one hiding in the
oversell question. `Reserved` holds `mine` but no **reservation token**: you can't tell your
reservation from another device's, can't release a specific one idempotently, and can't have
the server authoritatively enforce the hold. Name the field, and note how it connects to the
idempotency key you'll need in session 7. Fifth time asking.
