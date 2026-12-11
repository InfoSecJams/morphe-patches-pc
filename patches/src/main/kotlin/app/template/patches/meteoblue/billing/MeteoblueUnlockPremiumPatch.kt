package app.template.patches.meteoblue.billing

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.shared.Constants
import app.template.patches.shared.returnEarly

// meteoblue Weather (com.meteoblue.droid) v Cirrus Uncinus 3.1.12
//
// Premium features are gated behind a Google Play Billing subscription
// (package: com.meteoblue.droid). The billing flow:
//
//   per-product StateFlow<StoreState> (cached in the BillingDataSource)
//     StoreState sealed class (3.1.12, obfuscated as La30; — abstract base
//     with a boolean field):
//       PurchasedOK(purchaseDate: J)   ← Ly20; user has valid purchase
//       NotPurchasedOK                 ← Lx20; singleton
//       BillingError(message)          ← Ls20; + Lt20;/Lu20;/Lv20; error
//                                        singletons (abstract base Lz20;)
//       (the r20/q20/o20/p20 hierarchy is a SEPARATE entitlement state
//       machine, unrelated to the billing gate — do not touch it)
//
//   isPurchased(product) awaits the flow's first emission and maps it:
//     storeState instanceof StoreState.PurchasedOK → Boolean
//
//   AppMainViewModel and the weather repository observe isPurchased() and
//   update the app's premium state. StoreViewModel also reads the same
//   StateFlow (via repository.g) to render the purchase screen UI
//   (showing "Purchased" vs purchase button).
//
// 3.1.12 is fully R8-obfuscated (three classes.dex files):
//   BillingRepository → v30 (implementor of the non-obfuscated
//   BillingRepositoryInterface), BillingDataSource → h30,
//   StoreState → a30, PurchasedOK → y20(J), StateFlow → a65 (impl ea4/c65,
//   factory d65.a), Flow → fn1, PurchasableProduct → x30 (enum).
//
// On a re-signed build:
//   - Google Play Billing rejects the session (cert mismatch)
//   - the cached StoreState flow stays at its initial sentinel
//   - isPurchased() emits false continuously
//   - All premium features remain locked
//
// Patch strategy (unchanged since 3.1.9 — only the target classes rotated):
//
// IsPurchasedFingerprint → h30.a(product)  (per-product StateFlow source)
//   v30.a (isPurchased) derives its cold Flow<Boolean> from THIS flow via
//   the pg lambda (check-cast a30 → instanceof y20 → TRUE), so seeding it
//   with PurchasedOK(purchaseDate) makes every premium gate report true. We
//   inject at index 0 to return a MutableStateFlow initialised to
//   PurchasedOK(futureDate):
//     d65.a(obj) creates a c65 (MutableStateFlow) wrapping the value —
//     c65 implements a65 (StateFlow), the method's declared return type,
//     so the injection passes ART verification.
//   y20(J) takes a Long purchaseDate (epoch millis). Use 4102444800000L
//   (2100-01-01 00:00:00 UTC) so any UI showing the purchase date renders a
//   sane future value rather than 31.12.1969 (Unix epoch 0). The app does
//   not validate this value — the gate only checks instanceof y20.
//   (v30.a itself is NOT patched: its declared return Lq30; is a final
//   class, and returning a c65 from it would fail verification.)
//
// REMOVED (since v1.3.15): the getStoreStateFlow patch. v30.f (the 3.1.9
// qm7.m analog) reads the raw z54.h map flow whose stateIn initial value
// is Integer 0 and whose emissions are Integer-mapped downstream in the
// AppMainViewModel / StoreViewModel lambdas. Replacing it with a constant
// StoreState flow crashed 3.1.9 with "ClassCastException: a10 cannot be
// cast to java.lang.Integer" — the same crash would happen here.
//
// The obfuscated names are pinned in Fingerprints.kt; the signature is
// unique inside h30 in 3.1.12.
//
@Suppress("unused")
val meteoblueUnlockPremiumPatch = bytecodePatch(
    name = "Unlock Premium",
    description = "Unlocks all meteoblue Weather premium features by making the billing " +
        "repository always report an active purchase.",
    default = true,
) {
    compatibleWith(Constants.METEOBLUE_COMPATIBILITY)
    dependsOn(meteoblueDisableLicenseCheckPatch, meteoblueStripPairipPatch)

    execute {
        // h30.a(product) (per-product StateFlow source) → always emit
        // PurchasedOK(purchaseDate)
        //
        // Original: cached StateFlow<StoreState> backed by the billing
        //           client; v30.a (isPurchased) maps it via the pg lambda
        //           (check-cast a30 → instanceof y20 → Boolean).
        // Patched:  MutableStateFlow initialised to PurchasedOK(purchaseDate)
        //
        // y20(J) constructor takes a Long purchaseDate (epoch millis).
        // Use 4102444800000L (2100-01-01 00:00:00 UTC) so any UI showing the
        // purchase date renders a sane future value rather than 31.12.1969
        // (Unix epoch 0). The app does not validate this value — it only
        // checks instanceof y20.
        //
        // Method has .locals 4 (v0–v3 free, params p0/p1 untouched).
        //
        // Smali injected at index 0 (before any original instructions):
        //   new-instance v0, Ly20;
        //   const-wide v1, 0x3BA6A7A000L   # 4102444800000 ms = 2100-01-01 UTC
        //   invoke-direct {v0, v1, v2}, Ly20;-><init>(J)V
        //   invoke-static {v0}, Ld65;->a(Ljava/lang/Object;)Lc65;
        //   move-result-object v0
        //   return-object v0
        //
        IsPurchasedFingerprint.method.addInstructions(
            0,
            """
                new-instance v0, Ly20;
                const-wide v1, 0x3BA6A7A000L
                invoke-direct {v0, v1, v2}, Ly20;-><init>(J)V
                invoke-static {v0}, Ld65;->a(Ljava/lang/Object;)Lc65;
                move-result-object v0
                return-object v0
            """.trimIndent(),
        )
    }
}
