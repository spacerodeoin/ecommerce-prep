# Session 14 — System Design Round

No code. A 45-minute design interview, run against the clock, with scripted interruptions.
Sessions 1–13 were the components; this is whether you can assemble them and defend the seams.

## The prompt

> Design the **browse → search → cart → checkout client** for a Flipkart / Meesho / Myntra-scale
> app during a festival sale. The catalog is millions of SKUs; prices and stock change under
> you continuously; the network is flaky and metered; the phone is a ₹8,000 Android device.
> Your client must feel instant, never charge a wrong price, never oversell, and never lose a
> cart or an order.

Start by drawing the funnel end to end and naming, for each stage, which session owns it:
**feed/search → PDP → cart → checkout → post-purchase**.

## Constraints to pin down in the first 5 minutes

Say these back before designing:

- **The server is the source of truth and it moves.** Price, stock, ranking all change while a
  screen is open. Every local view is a cache (the track's whole spine). (Sessions 6, 5, 9.)
- **Instant or nothing.** Users abandon on a spinner. Optimism, caching, and paging exist to
  hide latency. (Sessions 1, 2, 9, 10.)
- **Money must be exact and honest.** Minor units, stated rounding, price-at-add vs price-now,
  placed ≠ paid. (Sessions 3, 6, 7.)
- **Offline is normal, not exceptional.** Metros have dead patches; sales spike data. The cart
  survives offline and reconciles. (Sessions 4, 7.)
- **Correct counting.** Impressions and ranking drive money; don't double-count or clump.
  (Sessions 11, 12.)

## Draw these, and be ready to zoom into any one

1. **The list path** — search combine + debounce + latest-wins (S2) → paging state machine
   (S1) → stable-id diffing to the UI (S8) → impression tracking on scroll (S11) → feed
   ranking/diversity behind it (S12). What's a `Flow`, what's a reducer, what's pure.
2. **The product-data path** — stale-while-revalidate cache (S9) serving the PDP instantly,
   revalidating underneath; price-change detection (S6) and stock/availability (S5) layered on.
3. **The cart path** — cart reducer with derived totals (S3), offline mutation log + three-way
   merge on reconnect (S4), price re-check at checkout (S6), reservation on add (S5).
4. **The checkout path** — idempotent placement with reconcile-on-timeout (S7), pending-payment
   handling, and the wishlist's optimistic pattern (S10) reused for every instant mutation.

## Scripted interruptions (the interviewer will cut in)

Answer each in 2–3 minutes, then return to your diagram.

1. *"The price on the PDP is served from cache and it's 30 seconds stale. The user taps Buy. Walk
   me from tap to charge and tell me exactly where you re-validate the price."* (S9, S6, S7.)
2. *"Two devices, same account. One adds to cart offline on a flight; the other checks out. They
   reconnect. What does the cart look like, and who's told what?"* (S4, S3.)
3. *"The user taps Place Order, the socket dies, they tap again. Trace both taps. Now the app is
   killed mid-placement — cold start."* (S7.)
4. *"Festival sale: 50k users hit the same trending product the instant its cache goes stale.
   What happens to your backend, and what in the client prevents it?"* (S9 single-flight.)
5. *"The feed re-ranks every refresh and the user sees the list reshuffle under their thumb. Bug
   or feature? Fix it."* (S12, S1, S8.)
6. *"An item in the cart sold out while the user was on the payment screen. What do they see, and
   at which layer did you catch it?"* (S5, S3, S7.)

## Rubric (how a staff answer scores)

| Dimension | Senior | Staff |
|---|---|---|
| **Cache honesty** | Caches to be fast | Every local view is explicitly a stale view of a moving server; models the gap (S6/9) |
| **Instant + correct** | Picks one | Optimistic UI with rollback AND a reconcile that makes the server truth win (S10/7/4) |
| **Money** | Avoids `Double` | Minor units, stated rounding, price-at-add vs now, placed ≠ paid, re-check at the buy boundary (S3/6/7) |
| **Idempotency** | Retries | Keys placements, reconciles on unknown, single-flights cache revalidation (S7/9) |
| **Offline** | Handles errors | Designs offline-first: durable cart, three-way merge, surfaced conflicts (S4) |
| **Lists at scale** | Uses Paging + DiffUtil | Empty-vs-unloaded, stable-id diffing, latest-wins search, stable ranking (S1/2/8/12) |
| **Type honesty** | Models states | For each component, names the one thing its types *can't* express and what he'd add (the 13 planted deficiencies) |

## The through-line to land in your closing

Say it explicitly: **every screen in this app is a local approximation of a server that never
stops moving, and the entire craft is modelling that gap honestly instead of pretending it's
zero.** A page not yet loaded, a price that changed, a stock you couldn't fetch, a cart that
diverged, an order you couldn't confirm, an optimistic tap not yet saved. The client's job is
to feel instant *and* to never let the approximation masquerade as the truth.

## The deficiency thread, cashed in

Each session hid a type that couldn't express a correct answer. Notice how many converge on the
same two missing ideas — **identity** (a device id, a session id, a mutation/idempotency key, an
etag) and **provenance/time** (price-at-when, version, generation, timestamp). Be ready to name
all thirteen and group them; that grouping is the strongest thing you can show a staff
interviewer.

## How to run this session with me

Give me the opening (constraints + top-level funnel diagram) as your first message. I'll play
the interviewer: cut in with the interruptions above in a deliberately inconvenient order, push
on any hand-wave, and score you against the rubric at the end. Bring all thirteen components —
I'll know if you skip one.
