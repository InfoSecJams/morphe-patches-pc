/**
 * 1.4.2 (versionCode=219) Hermes-bytecode pattern set for the Aviate Premium patch.
 *
 * This file is a documentation/reference-only artifact: the live patch lives in
 * AviatePremiumPatch.kt. Copy the `setOf(...)` block below into the
 * `hermesPatch { ... }` call there when patching 1.4.2.
 *
 * Every pattern below was verified to appear EXACTLY ONCE in
 * aviate-1.4.2/extracted/assets/index.android.bundle (HBC v98,
 * instOffset = 0x427424), and every replacement is byte-length-preserving.
 *
 * File offsets (from bundle.disasm/metadata.json functionHeaders):
 *   1. refreshCallbackNoop      closure fn #16932 @ 0x6f3c3c (bytecode 0x32c578)
 *   2. effectiveNativeAccess    closure fn #23615 @ 0x79e8c5 (bytecode 0x3d7201)
 *   3. isProUser                fn #7483  @ 0x5784e3 (bytecode 0x1b0e1f)
 */
package app.template.patches.aviate.premium

// 1. Hydration / refresh callback no-op (closure fn #16932).
//    In 1.4.2 the SubscriptionProvider useState initializer is
//    hydrateSubscriptionData (fn #7811), which returns a whole entitlement
//    snapshot object - there is no single LoadConstFalse seed to flip.
//    Instead we no-op the callback that recomputes and STORES the entitlement,
//    so the pro state is never overwritten with a "free" snapshot.
val refreshCallbackNoop_142 =
    "89 04 02 93 00 D5 06 04 00 04 04 34" to
    "93 00 76 00 00 D5 06 04 00 04 04 34"

// 2. effectiveNativeAccess selector -> true (closure fn #23615).
//    1.4.2 analogue of computeIsPro: the selector every Pro consumer reads
//    through useSubscription() / useProEntitlement(). Whole 42-byte body is
//    required for uniqueness (first-4 bytes alone appear 474 times).
val effectiveNativeAccess_142 =
    "34 03 01 3B 02 03 09 93 00 6C 02 02 00 34 04 00 3B 04 04 01 6E 04 04 00 02 3B 03 03 0A 45 02 02 00 1F E2 6E 01 03 00 02 76 00" to
    "95 00 76 00 02 03 09 93 00 6C 02 02 00 34 04 00 3B 04 04 01 6E 04 04 00 02 3B 03 03 0A 45 02 02 00 1F E2 6E 01 03 00 02 76 00"

// 3. isProUser -> true (fn #7483, offline AsyncStorage path - widget / native bridge).
val isProUser_142 =
    "93 03 93 06 93 00 93 01" to
    "95 00 76 00 93 00 93 01"
