/**
 * 1.6.1 (versionCode=231) Hermes-bytecode pattern set for the Aviate Premium patch.
 *
 * Bundle: assets/index.android.bundle — HBC v98, 10,952,344 bytes.
 * Every pattern below was verified to appear EXACTLY ONCE in the 1.6.1 bundle
 * and every replacement is byte-length preserving (26 bytes changed in total).
 *
 * Same seven-site structure as 1.5.1 (see AviatePremiumPatch_151.kt). Differences:
 *   - isFeatureGated / isGrandfatheredFeature grew from 30 to 50 bytes
 *     (they now call a find() closure before returning requiresPro /
 *     grandfatheredAccess), so the pattern covers the whole 50-byte body.
 *   - deriveNativeSubscriptionActive: the 'activeWhenVerified' string id changed
 *     (low byte 0x6B -> 0x19), so the 1.5.1 pattern no longer matches.
 *
 * HBC v98 opcodes used:
 *   0x95 Reg8 = LoadConstTrue     0x93 Reg8 = LoadConstUndefined
 *   0x96 Reg8 = LoadConstFalse    0x76 Reg8 = Ret
 *
 * Sites (function table offsets in the 1.6.1 bundle):
 *   A  0x556C8E  fn #8061  hasFeatureAccess       (shared 4-byte stub)
 *   B  0x5FB86F  fn #8063  isFeatureGated         (50 bytes)
 *   C  0x5FB8A1  fn #8064  isGrandfatheredFeature (50 bytes)
 *   D  0x79E59B  fn #17772 subscription refresh callback -> no-op
 *   E  0x5E314F  fn #7655  isProUser              (AsyncStorage / widget path)
 *   F  0x85E545  fn #25275 effectiveNativeAccess  (selector read by useSubscription)
 *   G  0x5CE10E  fn #6841  deriveNativeSubscriptionActive (35 bytes)
 *
 * Resulting behaviour: isProUser()/hasFeatureAccess()/hasFeatureFlag()/
 * isFeatureGated()/isGrandfatheredFeature()/effectiveNativeAccess()/
 * deriveNativeSubscriptionActive() all return true, and the refresh callback
 * never overwrites the Pro state with a server-side "free" snapshot.
 */
package app.template.patches.aviate.premium

// A. hasFeatureAccess()/hasFeatureFlag() shared stub: false -> true.
val hasFeatureFlag_161 =
    "96 00 76 00 99 02" to
    "95 00 76 00 99 02"

// B. isFeatureGated(featureId) -> true. Whole 50-byte body required for
//    uniqueness; replace the 6-byte CreateTopLevelEnvironment prologue with
//    LoadConstTrue r0, Ret r0 + 2 padding bytes (rest becomes dead code).
val isFeatureGated_161 =
    "41 01 01 00 00 00 89 02 01 37 01 00 02 34 02 00 3B 03 02 00 44 02 03 00 82 84 01 01 76 45 6E 01 02 03 01 B0 07 01 96 00 76 00 45 01 01 01 28 9F 76 01" to
    "95 00 76 00 00 00 89 02 01 37 01 00 02 34 02 00 3B 03 02 00 44 02 03 00 82 84 01 01 76 45 6E 01 02 03 01 B0 07 01 96 00 76 00 45 01 01 01 28 9F 76 01"

// C. isGrandfatheredFeature(featureId) -> true.
val isGrandfatheredFeature_161 =
    "41 01 01 00 00 00 89 02 01 37 01 00 02 34 02 00 3B 03 02 00 44 02 03 00 82 84 01 01 77 45 6E 01 02 03 01 B0 07 01 96 00 76 00 45 01 01 01 B8 A2 76 01" to
    "95 00 76 00 00 00 89 02 01 37 01 00 02 34 02 00 3B 03 02 00 44 02 03 00 82 84 01 01 77 45 6E 01 02 03 01 B0 07 01 96 00 76 00 45 01 01 01 B8 A2 76 01"

// D. Subscription refresh / hydration callback -> no-op (LoadConstUndefined, Ret).
//    fn #17772 (fetchWrapper/token/airline_owner_id refresh closure). Without
//    this the server snapshot ("free") overwrites the Pro state on every refresh.
val refreshCallbackNoop_161 =
    "89 04 02 93 00 D5 06 04 00 04 04 34" to
    "93 00 76 00 00 D5 06 04 00 04 04 34"

// E. isProUser(account) -> true (offline AsyncStorage path used by widgets).
val isProUser_161 =
    "93 03 93 06 93 00" to
    "95 00 76 00 93 00"

// F. effectiveNativeAccess() wrapper (fn #25275) -> true.
val effectiveNativeAccess_161 =
    "34 03 01 3B 02 03 09" to
    "95 00 76 00 02 03 09"

// G. deriveNativeSubscriptionActive(snapshot) -> true.
//    'activeWhenVerified' string id low byte changed 0x6B -> 0x19 vs 1.5.1.
val deriveNativeSubscriptionActive_161 =
    "89 02 01 45 01 02 00 19" to
    "95 00 76 00 45 01 02 00"
