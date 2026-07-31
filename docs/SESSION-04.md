# Session 4 — Offline Cart + Server Merge

## Your task

Implement `CartMerger.merge(base, local, server): MergeResult` in
`commerce-core/src/main/kotlin/dev/prep/offlinecart/CartMerger.kt`.

The tests are red. Make them green without editing them.

```bash
cd ~/StudioProjects/ecommerce-prep && ./gradlew :commerce-core:test --tests "dev.prep.offlinecart.*"
```

## The one idea

The user edits their cart on a train with no signal. Meanwhile the server cart changes too —
they were adding to it on their laptop, a coupon dropped a line, a SKU went out of stock. On
reconnect you have three versions: the **base** both sides last agreed on, the **local**
device version, and the **server** version. Overwriting either direction throws away a real
edit. This is a git-style three-way merge.

The rule per SKU is exactly diff3:
- both sides agree → take it;
- only one side moved from base → fast-forward to that side;
- both moved, differently → **conflict**.

And the conflict is the whole point. You resolve it (here: `max`, so a user's add is never
silently dropped) *and you record it*, so the app can tell them "we merged your cart, and this
line changed on another device" instead of silently picking a winner they'll only notice at
checkout.

## Rules the tests encode

1. `l == s` → take it, no conflict.
2. `l == b` → fast-forward to server; `s == b` → fast-forward to local.
3. Both changed differently → `Conflict`, resolved to `max(l, s)`, recorded.
4. A resolved quantity of 0 is omitted from `merged`.
5. Adds/removes are just quantity changes from/to zero — the same four rules cover them.

## Hints

- Iterate the union of all three key sets; read each side with `?: 0`.
- Compute `resolved` with the four-way `when`, then decide `conflict = l != s && l != b && s != b`.
- Only put `resolved > 0` entries into `merged`.

## When you're green

- The user removed an item offline; the server still has it because that removal never
  uploaded. Your merge sees `local=0, server=2, base=2` and fast-forwards to removed — good.
  But what if the base on the device is stale because a *different* offline edit is also
  queued? Whose base wins?
- `max` keeps the larger quantity. When is that exactly wrong — e.g. the user deliberately
  reduced quantity because they can only afford one?
- Two devices, both offline, both editing. They reconnect in some order. Is your merge
  order-independent (does A-then-B equal B-then-A)?

That last question is the **planted model deficiency**. The merge can only `union`/`max`
because the snapshots carry no time: there is no per-mutation timestamp or version, so
last-write-wins is impossible and you can't tell a fresh server change from a stale one. Name
what you'd attach to each mutation to make the merge order-independent and LWW-capable (think
vector clocks / Lamport timestamps). Fourth time asking.
