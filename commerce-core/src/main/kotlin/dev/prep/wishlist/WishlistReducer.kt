package dev.prep.wishlist

/**
 * Pure function: (wishlist, event) -> wishlist.
 *
 * Rules the tests encode:
 *
 *  1. `AddRequested` renders immediately: absent → `PENDING_ADD`. `RemoveRequested` on a
 *     `CONFIRMED` item → `PENDING_REMOVE` (rendered as gone).
 *  2. Confirmation settles the optimism: `AddConfirmed` → `CONFIRMED`; `RemoveConfirmed` →
 *     dropped.
 *  3. Failure rolls back to the truth: `AddFailed` → dropped (it never added);
 *     `RemoveFailed` → `CONFIRMED` (it's still there).
 *  4. Re-toggling cancels a pending op: `RemoveRequested` on a `PENDING_ADD` drops it;
 *     `AddRequested` on a `PENDING_REMOVE` restores `CONFIRMED`.
 *  5. `ServerSync` reconciles CONFIRMED items with the server set, but never clobbers a
 *     `PENDING_*` item — an in-flight optimistic mutation outranks a sync snapshot.
 *
 * Keep it pure.
 */
object WishlistReducer {

    fun reduce(wishlist: Wishlist, event: WishlistEvent): Wishlist {
        TODO("Session 10: implement me — read WishlistReducerTest first, it is the spec")
    }
}
