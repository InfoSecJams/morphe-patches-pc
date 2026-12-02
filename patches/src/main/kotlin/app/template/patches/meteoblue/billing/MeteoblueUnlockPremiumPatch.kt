package app.template.patches.meteoblue.billing

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.shared.Constants
import app.template.patches.shared.returnEarly

// meteoblue Weather (com.meteoblue.droid) v Cirrus Uncinus 3.1.9
//
// Premium features are gated behind a Google Play Billing subscription
// (package: com.meteoblue.droid). The billing flow:
//
//   getStoreStateFlow(product) → Flow<StoreState>
//     StoreState sealed class:
//       PurchasedOK(purchaseDate: Long)  ← user has valid purchase
//       NotPurchasedOK                   ← no purchase found
//       ErrorNoInternet | ErrorBillingUnavailable | ...  ← error states
//
//   isPurchased(product) maps the StoreState flow:
//     storeState instanceof StoreState.PurchasedOK → Boolean
//
//   AppMainViewModel and the weather repository observe isPurchased() and
//   update the app's premium state. StoreViewModel also reads
//   getStoreStateFlow() directly to render the purchase screen UI
//   (showing "Purchased" vs purchase button).
//
// 3.1.9 is fully R8-obfuscated (single classes.dex):
//   BillingRepository → qm7 (implementor of the non-obfuscated
//   BillingRepositoryInterface), BillingDataSource → u10,
//   StoreState → c10, PurchasedOK → a10, StateFlow → dw4 (factory ew4.a),
//   Flow → yk1, PurchasableProduct → g20.
//   kotlinx.coroutines.flow is stripped except internal exceptions, so the
//   injections below build a MutableStateFlow (dw4) directly instead of
//   using FlowKt.flowOf.//
// On a re-signed build:
//   - Google Play Billing rejects the session (cert mismatch)
//   - getStoreStateFlow() emits NotPurchasedOK or an error state
//   - isPurchased() emits false continuously
//   - All premium features remain locked
//
// Patch strategy:
//
// 1. IsPurchasedFingerprint → u10.e(product)  (per-product StateFlow source)
//    qm7.a (isPurchased) derives its Flow<Boolean> from THIS flow via
//    instanceof a10 → Boolean, so seeding it with PurchasedOK makes every
//    premium gate report true. We inject at index 0 to return a
//    MutableStateFlow initialised to PurchasedOK(futureDate):
//      ew4.a(obj) creates a dw4 (MutableStateFlow) wrapping the value —
//      dw4 implements bw4 (StateFlow), the method's declared return type,
//      so the injection passes ART verification.
//    (qm7.a itself is NOT patched: its declared return Lc20; is a final
//    class, and returning a dw4 from it would fail verification.)
//
// 2. GetStoreStateFlowFingerprint → qm7.m(product)  (getStoreStateFlow)
//    Reads the raw MutableStateFlow from the u10.E HashMap directly (not
//    via e()), so it needs its own patch. Declared return type is the
//    Lyk1; (Flow) interface — dw4 is assignable, so verification passes.
//    We return a MutableStateFlow that always emits PurchasedOK with a
//    future purchaseDate (Long parameter accepted by the a10(J)
//    constructor). This makes the store screen show "Purchased" instead
//    of the buy button.
//
// The obfuscated names are pinned in Fingerprints.kt; the signatures are
// unique inside qm7 in 3.1.9.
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
        // Patch 1: u10.e(product) (per-product StateFlow source) → always
        //          emit PurchasedOK
        //
        // Original: cached StateFlow<StoreState> backed by the billing client
        //           result; qm7.a (isPurchased) maps it via instanceof a10.
        // Patched:  MutableStateFlow initialised to PurchasedOK(purchaseDate)
        //
        // a10(J) constructor takes a Long purchaseDate (epoch millis).
        // Use 4102444800000L (2100-01-01 00:00:00 UTC) so any UI showing the
        // purchase date renders a sane future value rather than 31.12.1969
        // (Unix epoch 0). The app does not validate this value — it only
        // checks instanceof a10.
        //
        // Method has .registers 6 (locals v0–v3, params p0/p1 = v4/v5) —
        // v0–v2 are free, params stay untouched.
        //
        // Smali injected at index 0 (before any original instructions):
        //   new-instance v0, La10;
        //   const-wide v1, 0x3BA6A7A000L   # 4102444800000 ms = 2100-01-01 UTC
        //   invoke-direct {v0, v1, v2}, La10;-><init>(J)V
        //   invoke-static {v0}, Lew4;->a(Ljava/lang/Object;)Ldw4;
        //   move-result-object v0
        //   return-object v0
        //
        IsPurchasedFingerprint.method.addInstructions(
            0,
            """
                new-instance v0, La10;
                const-wide v1, 0x3BA6A7A000L
                invoke-direct {v0, v1, v2}, La10;-><init>(J)V
                invoke-static {v0}, Lew4;->a(Ljava/lang/Object;)Ldw4;
                move-result-object v0
                return-object v0
            """.trimIndent(),
        )

        // Patch 2: qm7.m(product) (getStoreStateFlow) → always emit PurchasedOK
        //
        // Original: StateFlow<StoreState> backed by the billing client result
        // Patched:  MutableStateFlow initialised to PurchasedOK(purchaseDate)
        //
        // a10(J) constructor takes a Long purchaseDate (epoch millis).
        // Use 4102444800000L (2100-01-01 00:00:00 UTC) so the store screen shows
        // "valid 1 year" from a future date rather than 31.12.1969 (Unix epoch 0).
        // The app does not validate this value — it only checks instanceof a10.
        //
        // Method has .registers 3 (local v0, params p0/p1 = v1/v2). const-wide v1
        // clobbers p0/p1, which is safe because we return immediately.
        //
        // Smali:
        //   new-instance v0, La10;
        //   const-wide v1, 0x3BA6A7A000L   # 4102444800000 ms = 2100-01-01 UTC
        //   invoke-direct {v0, v1, v2}, La10;-><init>(J)V
        //   invoke-static {v0}, Lew4;->a(Ljava/lang/Object;)Ldw4;
        //   move-result-object v0
        //   return-object v0
        //
        GetStoreStateFlowFingerprint.method.addInstructions(
            0,
            """
                new-instance v0, La10;
                const-wide v1, 0x3BA6A7A000L
                invoke-direct {v0, v1, v2}, La10;-><init>(J)V
                invoke-static {v0}, Lew4;->a(Ljava/lang/Object;)Ldw4;
                move-result-object v0
                return-object v0
            """.trimIndent(),
        )
    }
}
