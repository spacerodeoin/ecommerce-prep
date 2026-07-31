# E-commerce Android — Staff/Senior Prep Track

Target companies: Flipkart, Meesho, Myntra.
Format: build → break → interrogate. I write a spec plus a failing test suite; you
implement; I review as a staff interviewer, then escalate.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test
```

Pure Kotlin/JVM — the whole suite runs in seconds, no emulator, no Room, no Retrofit, no real
`PagingSource`. Every real-world concern (a page load, a stale cache, a diverged offline cart,
an in-flight order) is modelled as data so the logic that reacts to it is testable without a
device. Session 2 uses real coroutine `Flow` (combine / debounce / flatMapLatest) tested with
`runTest` + Turbine — because "search + filters with Flow" *is* the exercise there. Each
session lives on its own branch, `session-NN`, chained so each contains everything before it.

## Status

| # | Session | Branch | State |
|---|---|---|---|
| 1 | Paging state machine | `session-01` | 🔴 scaffolded |
| 2 | Search + filters with Flow combine | `session-02` | 🔴 scaffolded |
| 3 | Cart state management | `session-03` | 🔴 scaffolded |
| 4 | Offline cart + server merge | `session-04` | 🔴 scaffolded |
| 5 | Inventory / stock & reservation | `session-05` | 🔴 scaffolded |
| 6 | Price & discount correctness | `session-06` | 🔴 scaffolded |
| 7 | Checkout / order placement | `session-07` | 🔴 scaffolded |
| 8 | List diffing (DiffUtil-style) | `session-08` | 🔴 scaffolded |
| 9 | Stale-while-revalidate cache | `session-09` | 🔴 scaffolded |
| 10 | Optimistic wishlist mutations | `session-10` | 🔴 scaffolded |
| 11 | Impression / analytics tracking | `session-11` | 🔴 scaffolded |
| 12 | Feed ranking / dedup / diversity | `session-12` | 🔴 scaffolded |
| 13 | Returns / refunds state machine | `session-13` | 🔴 scaffolded |
| 14 | System design round | `session-14` | 📄 prompt + rubric |

Every session is red on purpose. You build them in order; I review each when it's green.

## The through-line

One idea recurs in every session, in a different costume. **What you show is not what's
true.**

The client is a cache of a server that never stops moving. You paginate a list that is being
re-sorted under you; you show a price that changed while the page was open; you hold a cart on
a plane while the warehouse sells the last unit; you optimistically star an item before the
write lands. Every screen is a *local approximation* of a server truth, and the whole craft is
modelling the gap honestly instead of pretending it's zero.

| Session | The approximation | Cost of pretending it's the truth |
|---|---|---|
| 1 | A page not yet loaded | Render "no results" for a list that is still loading |
| 2 | A search result from a stale query | Show shoes for a query the user already changed to shirts |
| 3 | A cart total you stored | Charge a total that drifted from the line items |
| 4 | The on-device cart | Silently overwrite the cart the user built on their laptop |
| 5 | A stock count you fetched | Sell the last unit twice; hide an item whose stock you just don't know |
| 6 | The price on the product page | Charge the price-at-checkout without telling anyone it moved |
| 7 | An order whose ack you didn't get | Place it twice, or drop a paid order as "failed" |
| 8 | Position in a list | Animate a moved row as a delete-and-insert, losing its state |
| 9 | A cached product | Block the screen on a network round-trip you didn't need |
| 10 | An optimistic star | Leave it starred after the write failed |

A second theme runs alongside it, worth more than any single session: **can this type express
every correct answer?** Each session plants one model deficiency — a signature that cannot
represent something the caller genuinely needs (empty-vs-unloaded, price-then-vs-now,
optimistic-vs-confirmed). Finding it *before* you implement to it is the habit interviewers
are really testing. I plant one every time and tell you to go find it.

## Sessions

**1 — Paging state machine.** The core of Paging 3 as a pure reducer: appended/prepended
pages, per-direction load state (refresh / append / prepend), dedup across page boundaries,
end-of-pagination detection, and retry — with `Empty` a first-class state distinct from
"not loaded yet".

**2 — Search + filters with Flow combine.** Real coroutine `Flow`: `combine(query, filters,
sort)`, debounce the query, `flatMapLatest` into a search that cancels stale work, and emit
results tagged so a late emission can be recognised as stale. Tested on virtual time.

**3 — Cart state management.** A reducer over add / remove / setQty / coupon, line-item merge
by SKU, quantity caps, remove-at-zero, and a subtotal that is *derived*, never stored — so it
cannot drift from the lines it sums.

**4 — Offline cart + server merge.** A durable mutation log and a three-way merge of the local
cart against the server cart on reconnect, with per-line conflict resolution that surfaces
"we changed your cart" instead of silently picking a side.

**5 — Inventory / stock & reservation.** Availability as a state machine (Available / Reserved
/ OutOfStock / Unknown), TTL reservations, oversell prevention, and `Unknown` held apart from
`OutOfStock` — a stock you failed to fetch is not a stock of zero.

**6 — Price & discount correctness.** Money in minor units, percentage vs flat discounts,
coupon stacking order, tax, rounding as a stated policy, and price-at-add held distinct from
price-now so a change is detectable at checkout instead of silently charged.

**7 — Checkout / order placement.** Cart → Placing → Placed / Failed / NeedsReconcile, an
idempotency key so a retried submit never double-places, and `Placed` that can carry a still-
pending payment rather than lying that money moved.

**8 — List diffing (DiffUtil-style).** A pure minimal-diff over two lists keyed on *stable
id*: insert / remove / move / change, with identity separated from content so a move keeps the
row (and its scroll/animation state) instead of destroying and recreating it.

**9 — Stale-while-revalidate cache.** A cache entry that can be Fresh, Stale-serving-while-
revalidating, or Error-keeping-last-good — TTL and soft-TTL, so the UI shows instantly from
stale data and refreshes underneath instead of blocking on the network.

**10 — Optimistic wishlist mutations.** Optimistic add/remove that render immediately, a
pending-vs-confirmed distinction in the type, rollback on failure, and reconciliation against
the server's truth without flicker or lost intent.

**11 — Impression / analytics tracking.** Viewability (≥ 50% for ≥ 1s), per-session dedup so
one product scrolled past twice logs once, debounced flush, and batching — the pure core of
an impression pipeline that must not double-count or miss.

**12 — Feed ranking / dedup / diversity.** A pure ranker: score, dedup by product, and enforce
diversity (no three from one seller in a row) while preserving stable order for unchanged
inputs — the logic behind a "For You" feed that can't repeat or clump.

**13 — Returns / refunds state machine.** The post-purchase lifecycle: Requested → Approved →
PickedUp → Refunded, with rejection and the refund-issued-but-not-settled gap modelled rather
than assumed, and terminal states that absorb late webhooks.

**14 — System design round.** A 45-minute prompt with scripted interruptions and a rubric:
design the browse → search → cart → checkout client for a festival-sale-scale catalog, under a
price/stock backend that changes under you and a flaky metered network. Ties the rest together.

## Not covered, worth knowing exists

Image loading / prefetch and memory budgets on low-end devices; deep-link and app-restore into
a mid-funnel screen; A/B assignment stability across sessions; payment-instrument tokenization
(see the fintech track); GraphQL/BFF field selection and over-fetch; seller-side catalog
ingestion; localized pricing and multi-currency carts; PDP variant selection (size/colour)
state; recently-viewed and cross-device continuity.
