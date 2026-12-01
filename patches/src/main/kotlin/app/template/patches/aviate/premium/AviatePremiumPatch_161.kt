/**
 * 1.6.1 (versionCode=231) Hermes-bytecode pattern set for the Aviate Premium patch.
 *
 * Bundle: assets/index.android.bundle - HBC v98, 10,952,344 bytes.
 * Every pattern below was verified to appear EXACTLY ONCE in the 1.6.1 bundle
 * and every replacement is byte-length preserving.
 *
 * Same seven-site structure as 1.5.1 (see AviatePremiumPatch_151.kt). Differences:
 *   - isFeatureGated / isGrandfatheredFeature grew from 30 to 50 bytes
 *     (they now call a find() closure before returning requiresPro /
 *     grandfatheredAccess), so the whole 50-byte body is replaced.
 *   - deriveNativeSubscriptionActive: the 'activeWhenVerified' string id changed
 *     (low byte 0x6B -> 0x19), so the 1.5.1 pattern no longer matches.
 *
 * Decoder safety: every replacement is a sequence of COMPLETE instructions.
 * Dead code after the early Ret is padded with "96 00" (LoadConstFalse r0),
 * never with raw leftover bytes - a truncated instruction after the Ret makes
 * linear disassemblers (hermes-dec) derail, even though the runtime never
 * executes it. Site G additionally keeps "89 02 01" (LoadParam r2, 1) so the
 * 35-byte body stays instruction-aligned (4+3+28).
 *
 * HBC v98 opcodes used:
 *   0x95 Reg8 = LoadConstTrue     0x93 Reg8 = LoadConstUndefined
 *   0x96 Reg8 = LoadConstFalse    0x76 Reg8 = Ret
 *   0x89 R8,U8 = LoadParam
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
//    Only byte 0 changes (96 -> 95), so the trailing original bytes stay
//    instruction-aligned.
val hasFeatureFlag_161 =
    "96 00 76 00 99 02" to
    "95 00 76 00 99 02"

// B. isFeatureGated(featureId) -> true. Whole 50-byte body required for
//    uniqueness; rebuilt as LoadConstTrue r0, Ret r0 + LoadConstFalse padding.
val isFeatureGated_161 =
    "41 01 01 00 00 00 89 02 01 37 01 00 02 34 02 00 3B 03 02 00 44 02 03 00 82 84 01 01 76 45 6E 01 02 03 01 B0 07 01 96 00 76 00 45 01 01 01 28 9F 76 01" to
    "95 00 76 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// C. isGrandfatheredFeature(featureId) -> true.
val isGrandfatheredFeature_161 =
    "41 01 01 00 00 00 89 02 01 37 01 00 02 34 02 00 3B 03 02 00 44 02 03 00 82 84 01 01 77 45 6E 01 02 03 01 B0 07 01 96 00 76 00 45 01 01 01 B8 A2 76 01" to
    "95 00 76 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// D. Subscription refresh / hydration callback -> no-op (LoadConstUndefined, Ret).
//    fn #17772 (fetchWrapper/token/airline_owner_id refresh closure). Without
//    this the server snapshot ("free") overwrites the Pro state on every refresh.
val refreshCallbackNoop_161 =
    "89 04 02 93 00 D5 06 04 00 04 04 34 05 01 3B 09 05 00 3B 07 05 01 5E 06 07 06 6E 06 09 00 06 44 06 06 00 80 44 08 06 01 F0 94 01 16 02 08 01 93 06 B0 09 02 45 06 08 02 33 BB 5E 08 07 07 6E 08 09 00 08 45 08 08 03 4E FA 6E 0A 08 00 06 10 08 06 94 06 B2 06 0A 10 06 08 5E 08 07 06 6E 08 09 00 08 44 0A 08 00 80 44 08 0A 04 92 6C 08 08 0A B3 E3 01 00 00 06 45 0A 04 05 70 F4 D3 11 0A 00 45 0A 04 05 70 F4 D6 CD 01 00 00 0A 06 45 0A 04 06 6F F4 D3 11 0A 00 45 04 04 06 6F F4 D6 B6 01 00 00 04 08 89 0A 01 5E 04 07 05 6E 04 09 00 04 45 04 04 07 6D F2 6F 08 04 00 0A 06 B2 1A 08 5E 04 07 05 6E 04 09 00 04 45 04 04 08 F4 FF 6E 04 04 00 08 B0 07 04 96 02 76 02 44 04 0A 09 C4 B6 19 00 00 00 04 FB 01 44 06 0A 09 C4 44 04 06 0A F3 6C 04 04 06 B0 38 04 45 04 0A 0B E3 92 94 0C B6 2B 00 00 00 04 FB 01 45 06 0A 0B E3 92 44 04 06 0A F3 6C 04 04 06 94 0C B2 12 04 45 06 0A 0B E3 92 44 04 06 0A F3 6C 0C 04 06 AE 10 44 06 0A 09 C4 44 04 06 0A F3 6C 0C 04 06 B2 21 0C 5E 04 07 08 6E 04 09 00 04 44 0B 04 0C 23 45 06 0B 0D A9 88 90 04 A8 74 6F 04 06 0B 04 0C 45 04 0A 0E D4 8E B6 47 00 00 00 04 FB 01 45 06 0A 0E D4 8E 44 04 06 0A F3 6C 04 04 06 B2 30 04 5E 04 07 08 6E 04 09 00 04 44 0C 04 0C 23 45 0B 0C 0D A9 88 45 06 0A 0E D4 8E 44 04 06 0A F3 6C 06 04 06 90 04 A9 65 6F 04 0B 0C 04 06 46 06 0A 0F 77 3D 01 00 02 04 35 04 00 00 B8 0A 02 00 95 02 17 03 06 02 52 04 03 00 45 06 08 10 19 B6 52 04 06 01 45 06 08 11 B7 A2 52 04 06 02 45 06 08 12 97 B4 19 03 06 01 52 04 03 03 45 06 08 12 97 B4 16 03 06 01 93 0B B0 09 03 45 0B 06 13 94 B6 D1 06 0B 01 94 0B 34 06 00 52 04 0B 04 45 0B 08 14 4C B1 52 04 0B 05 45 0B 08 15 7F 99 52 04 0B 07 52 04 0A 09 5E 07 07 05 6E 07 09 00 07 45 07 07 16 D2 A5 6E 07 07 00 08 52 04 07 0A 3B 06 06 01 6E 06 06 00 04 3B 05 05 0A 45 04 04 17 31 E1 6E 00 05 00 04 76 02 96 02 76 02" to
    "93 00 76 00 89 04 01 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// E. isProUser(account) -> true (offline AsyncStorage path used by widgets).
//    Three 2-byte instructions -> three 2-byte instructions, aligned.
val isProUser_161 =
    "93 03 93 06 93 00" to
    "95 00 76 00 93 00"

// F. effectiveNativeAccess() wrapper (fn #25275, 42 bytes) -> true.
val effectiveNativeAccess_161 =
    "34 03 01 3B 02 03 09 93 00 6C 02 02 00 34 04 00 3B 04 04 01 6E 04 04 00 02 3B 03 03 0A 45 02 02 00 31 E1 6E 01 03 00 02 76 00" to
    "95 00 76 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// G. deriveNativeSubscriptionActive(snapshot) -> true (fn #6841, 35 bytes).
//    'activeWhenVerified' string id low byte changed 0x6B -> 0x19 vs 1.5.1.
//    LoadParam r2, 1 is kept after the Ret so the body stays aligned.
val deriveNativeSubscriptionActive_161 =
    "89 02 01 45 01 02 00 19 B6 B0 09 01 45 01 02 01 B7 A2 B0 0F 01 45 02 02 02 97 B4 94 00 19 01 02 00 76 01" to
    "95 00 76 00 89 02 01 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"
