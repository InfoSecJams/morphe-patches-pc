/**
 * 1.6.4 (versionCode=237) Hermes-bytecode pattern set for the Aviate Premium patch.
 *
 * Bundle: assets/index.android.bundle - HBC v98, 11,321,408 bytes.
 * Every pattern below was verified to appear EXACTLY ONCE in the 1.6.4 bundle
 * and every replacement is byte-length preserving.
 *
 * Port of AviatePremiumPatch_161.kt (same structure) plus one new 1.6.4-only
 * site (T: login-path isPro force - see below). 1.6.4 rebuilt the
 * JS bundle, so every string id and most function offsets moved; the code
 * skeletons are unchanged. Per-site deltas vs 1.6.1:
 *   - B/C  isFeatureGated / isGrandfatheredFeature: same 50-byte bodies, the
 *     inner find-closure function id (0x4576/0x4577 -> 0x46F6/0x46F7) and the
 *     trailing 'requiresPro'/'grandfatheredAccess' string ids moved.
 *   - F    effectiveNativeAccess: same 42-byte body, 'effectiveNativeAccess'
 *     string id 0xE131 -> 0xE0D0.
 *   - G    deriveNativeSubscriptionActive: same 35-byte body, the three
 *     snapshot-field string ids moved (activeWhenVerified 0xB619 -> 0xB72A,
 *     grandfathered 0xB7A2 -> 0xA3CA, enterprise 0xB497 -> 0xB5A4).
 *   - H/I/J hydrateSubscriptionData: still 313 bytes, but the default-state
 *     object literal gained an 'effectiveNativeAccess' field, so the
 *     NewObjectWithBufferLong literal indices before each GetById moved
 *     (H context 75 60 06 00 -> EA DF 03 00). 'enterprise' is now stored as
 *     StrictNeq(snapshot.enterprise, null) - the LoadConstTrue replacement
 *     still satisfies it (true !== null).
 *   - K    contextHasFeatureAccess closure: same 75-byte body, 'isEnterprise'
 *     id 0x910B -> 0xF510.
 *   - L1/L2 TripCard/SharedTripCard: same 149-byte bodies; 'default' 0x72 ->
 *     0x73, 'jsx' 0xA8 -> 0xA9, TripCardExpressive/TripCardCompact id bytes at
 *     pattern offset 0x2C. The MMKV GetByIndex flip stays at pattern offset
 *     0x0D.
 *   - M    canChangeLabsFeature: same 127-byte body, five string ids moved.
 *   - N1/N2 date picker: UNCHANGED byte patterns (same fn shape, constants and
 *     registers) - carried over verbatim.
 *   - O1   'ok' check: the saga now uses the 5-byte GetByIdSHORT form for 'ok'
 *     (id 33536 -> 78 fits UInt8), so the pattern and padding shrank by one
 *     AsyncBreakCheck; the JmpTrue +0x40 to the ok-path is preserved.
 *   - O2   status-204 check: only the 'status' id byte moved (0xC0 -> 0xE7);
 *     the JStrictEqual branch offset changed 0x52 -> 0x56 and is preserved.
 *   - O3   final resolve: UNCHANGED byte pattern (saga offset 0x62, same as
 *     1.6.1) - carried over verbatim.
 *   - P    auth-generation wipe listener: fn #28276 @0x8E0F47 grew from 151 to
 *     177 bytes (the Labs screen state gained a slot; the wipe list is now
 *     env slots 8,13,15,17,19,11,10 and the refresh closure sits at env21).
 *     Whole-body no-op like 1.6.1.
 *   - S    post-commit refresh skip: UNCHANGED byte pattern (driver #30010
 *     +0x295 vs +0x28D in 1.6.1) - carried over verbatim.
 *
 * Decoder safety: every replacement is a sequence of COMPLETE instructions.
 * Dead code after the early Ret is padded with "96 00" (LoadConstFalse r0),
 * never with raw leftover bytes.
 *
 * HBC v98 opcodes used:
 *   0x95 Reg8 = LoadConstTrue     0x93 Reg8 = LoadConstUndefined
 *   0x96 Reg8 = LoadConstFalse    0x76 Reg8 = Ret
 *   0x89 R8,U8 = LoadParam        0x7E = AsyncBreakCheck
 *   0x10 R8,R8 = Mov
 *
 * Sites (function table offsets in the 1.6.4 bundle):
 *   B  0x61F9DD  fn #8129  isFeatureGated         (50 bytes)
 *   C  0x61FA0F  fn #8130  isGrandfatheredFeature (50 bytes)
 *   E  0x606D39  fn #7721  isProUser              (AsyncStorage / widget path)
 *   F  0x8A1694  fn #25899 effectiveNativeAccess  (selector read by useSubscription)
 *   G  0x5F5A7F  fn #7220  deriveNativeSubscriptionActive (35 bytes)
 *   H/I/J        fn #8120  hydrateSubscriptionData snapshot fields
 *   K  0x8A1961  fn #25905 SubscriptionContext hasFeatureAccess closure
 *   L1 0x6AADCE  fn #10804 TripCard       -> always TripCardCompact
 *   L2 0x6ADAE7  fn #10817 SharedTripCard -> always TripCardCompact
 *   M  0x68566B  fn #10271 canChangeLabsFeature -> always true (Labs switches)
 *   N1/N2        fn #9737  add-flight date picker past window stretched x24
 *   O1/O2/O3     fn #29779 setLabsEnabled saga -> treat every server response
 *                as a successful 204 AND resolve to the requested value
 *   P  0x8E0F47  fn #28276 auth-generation wipe listener -> no-op
 *   T  0x7D8EFB  fn #18156 server->state applier: state.isPro = true
 *                (1.6.4's Labs rows lock Pro switches off raw context isPro,
 *                which a fresh login sets to false - site K does not cover
 *                those readers)
 *   S  0x93D8F3  fn #30010 Labs toggle driver post-commit refresh -> skip
 */
package app.template.patches.aviate.premium

// B. isFeatureGated(featureId) -> true. Whole 50-byte body required for
//    uniqueness; rebuilt as LoadConstTrue r0, Ret r0 + LoadConstFalse padding.
val isFeatureGated_164 =
    "41 01 01 00 00 00 89 02 01 37 01 00 02 34 02 00 3B 03 02 00 44 02 03 00 82 84 01 01 F6 46 6E 01 02 03 01 B0 07 01 96 00 76 00 45 01 01 01 B0 A0 76 01" to
    "95 00 76 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// C. isGrandfatheredFeature(featureId) -> true.
val isGrandfatheredFeature_164 =
    "41 01 01 00 00 00 89 02 01 37 01 00 02 34 02 00 3B 03 02 00 44 02 03 00 82 84 01 01 F7 46 6E 01 02 03 01 B0 07 01 96 00 76 00 45 01 01 01 CB A3 76 01" to
    "95 00 76 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// E. isProUser(account) -> true (offline AsyncStorage path used by widgets).
//    Three 2-byte instructions -> three 2-byte instructions, aligned.
val isProUser_164 =
    "93 03 93 06 93 00" to
    "95 00 76 00 93 00"

// F. effectiveNativeAccess() wrapper (fn #25899, 42 bytes) -> true.
val effectiveNativeAccess_164 =
    "34 03 01 3B 02 03 09 93 00 6C 02 02 00 34 04 00 3B 04 04 01 6E 04 04 00 02 3B 03 03 0A 45 02 02 00 D0 E0 6E 01 03 00 02 76 00" to
    "95 00 76 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// G. deriveNativeSubscriptionActive(snapshot) -> true (fn #7220, 35 bytes).
//    LoadParam r2, 1 is kept after the Ret so the body stays aligned.
val deriveNativeSubscriptionActive_164 =
    "89 02 01 45 01 02 00 2A B7 B0 09 01 45 01 02 01 CA A3 B0 0F 01 45 02 02 02 A4 B5 94 00 19 01 02 00 76 01" to
    "95 00 76 00 89 02 01 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// H/I/J. hydrateSubscriptionData (fn #8120 @0x61F669) snapshot path: the three
//    GetById loads that copy the SERVER entitlement fields into the React state
//    object are forced to true, so the hydrated state itself is Pro:
//      H  +0xC7  GetById r8, r6, 'activeWhenVerified' -> PutOwnBySlotIdx slot 1 (isPro)
//      I  +0xD1  GetById r8, r6, 'grandfathered'      -> PutOwnBySlotIdx slot 2 (isGrandfathered)
//      J  +0xDB  GetById r8, r6, 'enterprise'         -> StrictNeq vs null -> slot 3 (isEnterprise)
//    Each GetById is SIX bytes in HBC v98 (0x45 = opcode, Reg8 dst, Reg8 obj,
//    UInt8 propIdx, UInt16 stringId LE) and is replaced by the equally long
//    "LoadConstTrue r8; Mov r8, r8; AsyncBreakCheck". H's pattern includes the
//    6 context bytes of the preceding NewObjectWithBufferLong literal index
//    (EA DF 03 00 in 1.6.4) for uniqueness; I/J keep the preceding
//    PutOwnBySlotIdx as context. The windows are adjacent, not overlapping.
val hydrateIsPro_164 =
    "00 00 EA DF 03 00 45 08 06 06 2A B7" to
    "00 00 EA DF 03 00 95 08 10 08 08 7E"

val hydrateIsGrandfathered_164 =
    "52 04 08 01 45 08 06 07 CA A3" to
    "52 04 08 01 95 08 10 08 08 7E"

val hydrateIsEnterprise_164 =
    "52 04 08 02 45 08 06 08 A4 B5" to
    "52 04 08 02 95 08 10 08 08 7E"

// K. SubscriptionContext hasFeatureAccess closure (fn #25905 @0x8A1961, 75
//    bytes): reads isEnterprise / isPro / isGrandfathered from the context
//    ENVIRONMENT and ORs them. Patched so every gate routed through the
//    context returns true regardless of state timing. First 7 bytes
//    (GetParentEnvironment r1, 0; LoadFromEnvironment r2, r1, 0) become
//    "LoadConstTrue r0; Ret r0" padded with LoadConstFalse r0 + AsyncBreakCheck
//    so the replacement ends exactly on the original instruction boundary at
//    offset 7; the rest is dead code kept verbatim. 16-byte prefix is unique.
val contextHasFeatureAccess_164 =
    "34 01 00 3B 02 01 00 45 01 02 00 10 F5 B0 09 01" to
    "95 00 76 00 96 00 7E 45 01 02 00 10 F5 B0 09 01"

// L1/L2. TripCard (fn #10804 @0x6AADCE) and SharedTripCard (fn #10817
//    @0x6ADAE7): both select the card variant with
//      GetByIndex r2, r2, 0   ; hookResult[0] = useMMKVBoolean('compact_cards')[0]
//      ...
//      JmpTrue r2 -> TripCardCompact branch
//    'compact_cards' defaults to unset/falsy, so 1.6.4 ships the EXPERIMENTAL
//    TripCardExpressive renderer by default - which is the broken/unresponsive
//    card. Flipping the GetByIndex index operand 0 -> 1 yields the MMKV SETTER
//    (always truthy), so the JmpTrue is always taken and the proven
//    TripCardCompact renderer is used unconditionally.
//    The 45-byte patterns span body offsets 0x30..0x5C and diverge only in the
//    final GetById string-id byte (0x7A vs 0x79), making each unique in the
//    bundle while both contain the target byte at pattern offset 0x0D.
val tripCardCompact_164 =
    "73 8B 00 01 6F 02 02 01 05 00 5E 02 02 00 5E 05 03 04 6E 05 04 01 05 44 05 05 02 A9 B0 26 02 5E 02 03 06 6E 02 04 01 02 45 07 02 03 7A" to
    "73 8B 00 01 6F 02 02 01 05 00 5E 02 02 01 5E 05 03 04 6E 05 04 01 05 44 05 05 02 A9 B0 26 02 5E 02 03 06 6E 02 04 01 02 45 07 02 03 7A"

val sharedTripCardCompact_164 =
    "73 8B 00 01 6F 02 02 01 05 00 5E 02 02 00 5E 05 03 04 6E 05 04 01 05 44 05 05 02 A9 B0 26 02 5E 02 03 06 6E 02 04 01 02 45 07 02 03 79" to
    "73 8B 00 01 6F 02 02 01 05 00 5E 02 02 01 5E 05 03 04 6E 05 04 01 05 44 05 05 02 A9 B0 26 02 5E 02 03 06 6E 02 04 01 02 45 07 02 03 79"

// ===== Site M: Labs screen - canChangeLabsFeature (fn #10271 @ 0x68566B, 127 bytes) =====
// The Labs settings rows (incl. 'radar' and 'flight_labels', both requiresPro +
// grandfatheredAccess) disable their Switch via Not(canChangeLabsFeature(...)).
// The stock body checks feature!='other', newValue!=defaultValue, proOnly ->
// isPro, and finally Number(APP_BUILD_NUMBER) >= feature.minVersionCode. The
// ENTIRE 127-byte body is replaced with LoadConstTrue r0; Ret r0 (dead code
// padded LoadConstFalse + a kept LoadParam for alignment).
val labsCanChange_164 =
    "89 03 01 45 02 03 00 31 91 B0 72 02 89 04 02 45 02 03 01 DB 90 D3 62 04 02 45 04 03 02 B4 F5 13 02 04 B0 15 04 45 05 03 03 91 E2 13 04 05 B2 06 05 89 04 03 10 02 04 B2 3E 02 34 04 00 3D 05 48 05 05 04 21 00 3B 06 04 00 3B 04 04 01 5E 04 04 00 93 01 6E 04 06 01 04 45 04 04 05 BB E0 6E 04 05 01 04 45 03 03 06 7A F3 94 01 D1 06 03 01 97 03 1D 02 04 03 76 02 95 01 76 01 96 01 76 01" to
    "95 00 76 00 89 00 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// ===== Sites N1/N2: manual add-flight date picker past window (fn #9737) =====
//   startDate = new Date(Date.now() - maxPastDays * 86400000)
//   endDate   = new Date(Date.now() + 63072000000)          // +2 years
// Scaling the day->ms constant x24 stretches the past window to ~11.8 years
// without touching any control flow. UNCHANGED from 1.6.1 (same 20-byte
// windows, unique in the 1.6.4 bundle); only the 4 Imm32 bytes change.
val manualAddPastWindowA_164 =
    "6C 16 16 17 8C 02 00 5C 26 05 21 02 18 02 26 50 16 02 86 16" to
    "6C 16 16 17 8C 02 00 A0 98 7B 21 02 18 02 26 50 16 02 86 16"

val manualAddPastWindowB_164 =
    "6C 17 17 19 8C 00 00 5C 26 05 21 00 18 00 26 50 17 00 86 17" to
    "6C 17 17 19 8C 00 00 A0 98 7B 21 00 18 00 26 50 17 00 86 17"

// ===== Sites O1/O2: Labs toggle PUT /flags/ completion (async helper fn #29779
// @0x9296A4, driven by the setLabsEnabled closure) =====
// Toggling a Labs feature PUTs /flags/<key>; the completion state then does
//   if (!resp.ok) throw Error('Could not update Labs feature (' + status + ')')
//   commitCallback(); if (resp.status !== 204) parseFlagEntry(resp.json())
// For Pro-gated keys the server answers 403, so the throw lands in the
// caller's catch which rolls the optimistic switch back and toasts.
//   O1 @ fn offset 0x0241 (abs 0x9298E5): GetByIdShort r8, r7, 'ok' (5B in
//       1.6.4 - id 78 fits UInt8) -> LoadConstTrue r8 + 3x AsyncBreakCheck.
//       The JmpTrue +0x40 to the ok-path is kept verbatim.
//   O2 @ fn offset 0x02A5 (abs 0x929949): GetByIdShort r9, r7, 'status'
//       -> LoadConstUInt8 r9, 204 + 2x AsyncBreakCheck padding. The following
//       JStrictEqual +0x56 (to the 204 path at 0x0307) is kept verbatim.
// Patterns include surrounding context for uniqueness (each verified to occur
// exactly once).
val labsFlagOkAlways_164 =
    "3B 07 07 04 44 08 07 09 4E 3B 07 01 04 B0 40 08" to
    "3B 07 07 04 95 08 7E 7E 7E 3B 07 01 04 B0 40 08"

val labsFlagStatus204_164 =
    "3B 07 07 04 44 09 07 06 E7 8B 07 CC D3 56 09 07" to
    "3B 07 07 04 8B 09 CC 7E 7E 8B 07 CC D3 56 09 07"

// O3 @ fn offset 0x0062 (abs 0x929706, UNCHANGED from 1.6.1): the async
// generator's FINAL resolved value is the server truth of the GET /flags
// re-read:
//   state 5 body (0x62): LoadFromEnvironment r7, r1, 4   (locals env)
//                        LoadFromEnvironment r7, r7, 0   (flag key)
//                        GetByVal           r9, r0, r7   (flags[key])
//                        LoadConstTrue      r7; StrictEq r10, r9, r7
// For Pro-gated keys the server never persisted, so the helper resolves FALSE
// and the toggle handler applies (flag, false) - switch reverts.
// Fix: resolve to the REQUESTED value instead of server truth. env1[1] is the
// captured `value` argument:
//   GetByVal r9, r0, r7  (5D 09 00 07) -> LoadFromEnvironment r9, r1, 1
// Same length (4 bytes). Enable -> true; disable -> false (key deleted,
// correct). Unconditional LoadConstTrue would corrupt disable. Both Labs
// handlers share this one helper, so one edit covers both. Occurs exactly once.
val labsFlagResolveRequested_164 =
    "3B 07 01 04 3B 07 07 00 5D 09 00 07 95 07 17 0A 09 07" to
    "3B 07 01 04 3B 07 07 00 3B 09 01 01 95 07 17 0A 09 07"

// P @ fn #28276 (177 bytes, 1 param) @0x008E0F47 - the Labs screen's
// subscribeAuthSessionGeneration listener (created by the 43-byte factory
// fn #22417 @0x00844F29 inside the Labs screen's useEffect). Fires on ANY
// auth-session-generation bump and WIPES all Labs state:
//   genRef(env2[20]).current++; setLabsItems(null) env2[8]; setFlagsSet(new
//   Set()) env2[13]; env2[15](new Set()); env2[17](null); env2[19](null);
//   env2[11](false); env2[10](null);
//   if (fetchWrapper.token) env2[21]();   // refreshLabs() re-syncs server truth = OFF
// Since the switch value is flagsSet.has(flag), the wipe + server re-sync is
// the revert. Fix: no-op the whole listener. Legit auth changes are covered
// because the Labs screen re-fetches on mount and unmounts on logout.
// Replacement: LoadConstUndefined r0; Ret r0, padded with complete
// instructions (LoadParam r2,1 + LoadConstFalse r0 x85) to keep hermes-dec
// instruction-aligned. Whole 177-byte body used as the pattern (unique).
val labsAuthWipeNoop_164 =
    "34 02 00 3B 04 02 14 44 03 04 00 14 2E 03 03 4A 04 03 00 14 00 3B 03 02 08 94 01 93 00 6E 03 03 00 01 3B 05 02 0D 3D 03 48 04 03 01 27 00 86 06 04 02 10 08 06 6B 04 04 01 88 04 06 04 6E 04 05 00 04 3B 04 02 0F 48 03 03 01 27 00 86 05 03 02 10 08 05 6B 03 03 01 88 03 05 03 6E 03 04 00 03 3B 03 02 11 6E 03 03 00 01 3B 03 02 13 6E 03 03 00 01 3B 03 02 0B 96 01 6E 03 03 00 01 3B 03 02 0A 6E 03 03 00 01 34 03 01 3B 04 03 00 3B 03 03 01 5E 03 03 0F 6E 03 04 00 03 44 03 03 03 80 44 03 03 04 F1 B2 0B 03 3B 02 02 15 6C 02 02 00 76 00" to
    "93 00 76 00 89 02 01 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// T @ fn #18156 (599 bytes, 2 params) @0x007D8D36 +0x1C5 (abs 0x7D8EFB) - the
// SubscriptionProvider's server->state applier (login / subscription refresh).
// 1.6.4's Labs rows lock Pro-gated switches with
//   locked = item.proOnly && !(subscription.isPro || subscription.isGrandfathered)
// (LabsScreen #11782 stores that OR into its env slot 5 at +0x106..+0x118),
// and the profile pill reads the same raw state - site K (context
// hasFeatureAccess) does NOT cover these readers. After a FRESH login the
// only writer of that state is this applier: it stores the raw server field
//   state.isPro = snapshot.activeWhenVerified      (GetById r6 @0x1C5)
//   state.isGrandfathered = snapshot.grandfathered (GetById r6 @0x1CF)
// which is false for a free account, so every Labs toggle reverts to a greyed
// switch + "Upgrade to Pro" until the next app start (site H only covers the
// startup AsyncStorage hydrate).
// Fix: force the isPro slot write to true (LoadConstTrue r6; Mov r6,r6;
// AsyncBreakCheck - same 6-byte shape as sites H/I/J). The grandfathered
// load and the PutOwnBySlotIdx are kept verbatim; deriveNativeSubscriptionActive
// (slot 10) is already forced true by site G. 16-byte window verified unique.
val loginApplyIsPro_164 =
    "45 06 08 10 2A B7 52 04 06 01 45 06 08 11 CA A3" to
    "95 06 10 06 06 7E 52 04 06 01 45 06 08 11 CA A3"

// ===== Radar-toggle revert fix (Labs screen driver #30010) =====
// Mechanism (device-verified + fully decoded): an ON toggle runs
//   state 1: guards + optimistic apply env14[19](flag, TRUE), then awaits
//            featureFlagsApi.setLabsEnabled(flag, {confirmDataDeletion:true})
//   state 5: resumes with a SIGNAL register (param1): undefined=fulfilled,
//            1=rethrow, 2=swallow. On a REJECTION (the 403 throws inside
//            fetchWrapper.fetch, so the saga rejects) the driver runs a
//            SWALLOWED-REJECTION block: gen-check, then settle(flag, FALSE)
//            = env14[19](flag, false) removing the optimistic overlay ->
//            the row falls back to server truth (OFF) - silent revert.
//   state 4 (plain call / commit re-entry): stores the resumed value into
//            env3[4] and commits applyFeatureFlagState(flag, env3[4]).
// The old S site (yield undefined after the post-commit re-assert) made
// things WORSE: the undefined yield resumed state 5 with signal=0 ->
// r3!==2 -> RE-ENTERED THE COMMIT with env3[4]=undefined ->
// applyFeatureFlagState(flag, undefined) DELETED the flag from the store
// snapshot and fired the notify, clobbering the optimistic set - that was
// the v1.5.3-v1.5.5 revert. S-v2 (below) returns DONE after the post-commit
// re-assert instead of yielding, so the commit re-entry can never happen.
// Three settle blocks are neutered (Call3 -> 6x AsyncBreakCheck); each
// pattern is anchored by the block's UNIQUE dispatch-jump Addr32 bytes
// (the seven settle blocks are otherwise byte-identical clones). The
// CATCH-path settles (deletion-required dialog / error toast) are kept.
// GenMismatch first: its span contains the S region in ORIGINAL form, and
// hermesPatch applies patterns sequentially.
val labsSettleGenMismatch_164 =
    "D6 AF 00 00 00 16 15 3B 15 01 03 3B 16 01 04 35 16 16 01 3B 19 16 03 3B 16 15 00 45 18 16 04 10 85 3B 17 15 04 3B 16 15 03 70 16 19 13 18 17 16 37 15 05 16 3B 15 15 05 B0 1D 15 48 15 09 05 12 00 86 16 15 06 10 1E 16 10 1D 08 6B 15 15 02 88 15 16 15 79 15 3B 15 01 04 35 15 15 01 3B 15 15 10 44 15 15 00 14 B0 0C 15 39 01 06 05 AF FB 02 00 00 3B 16 01 03 3B 15 01 04 35 15 15 01 3B 17 15 07 84 16 16 1D 79 6E 16 17 13 16 3B 15 15 12 6C 16 15 13 39 01 07 0A 10 02 05 39 01 08 05 02 15 19 19 00 00 90 02 01 00 52 15 16 00 76 15 39 01 06 14 3B 15 01 04 35 15 15 01 3B 15 15 10 44 15 15 00 14 B2 5C 15 3B 16 01 03 3B 15 01 04 3B 16 16 03 45 16 16 01 32 F4 35 15 15 02 3B 17 15 00 3B 15 15 01 5E 15 15 0F 6E 15 17 13 15 44 17 15 02 80 44 15 17 03 92 6C 15 15 17 D5 24 16 15 3B 15 01 03 3B 16 01 04 35 16 16 01 3B 16 16 13 3B 15 15 00 45 15 15 04 10 85 6F 15 16 13 15 12" to
    "D6 AF 00 00 00 16 15 3B 15 01 03 3B 16 01 04 35 16 16 01 3B 19 16 03 3B 16 15 00 45 18 16 04 10 85 3B 17 15 04 3B 16 15 03 70 16 19 13 18 17 16 37 15 05 16 3B 15 15 05 B0 1D 15 48 15 09 05 12 00 86 16 15 06 10 1E 16 10 1D 08 6B 15 15 02 88 15 16 15 79 15 3B 15 01 04 35 15 15 01 3B 15 15 10 44 15 15 00 14 B0 0C 15 39 01 06 05 AF FB 02 00 00 3B 16 01 03 3B 15 01 04 35 15 15 01 3B 17 15 07 84 16 16 1D 79 6E 16 17 13 16 3B 15 15 12 6C 16 15 13 39 01 07 0A 10 02 05 39 01 08 05 02 15 19 19 00 00 90 02 01 00 52 15 16 00 76 15 39 01 06 14 3B 15 01 04 35 15 15 01 3B 15 15 10 44 15 15 00 14 B2 5C 15 3B 16 01 03 3B 15 01 04 3B 16 16 03 45 16 16 01 32 F4 35 15 15 02 3B 17 15 00 3B 15 15 01 5E 15 15 0F 6E 15 17 13 15 44 17 15 02 80 44 15 17 03 92 6C 15 15 17 D5 24 16 15 3B 15 01 03 3B 16 01 04 35 16 16 01 3B 16 16 13 3B 15 15 00 45 15 15 04 10 85 7E 7E 7E 7E 7E 7E"

val labsSettleSwallow5_164 =
    "6F 15 16 13 15 12 10 02 07 39 01 08 07 02 15 19 19 00 00 68 02 01 00 52 15 00 00 76 15 10 02 07 39 01 08 07 79 00 D4 02 02 00 00 03 05 D4 73 01 00 00 03 04" to
    "7E 7E 7E 7E 7E 7E 10 02 07 39 01 08 07 02 15 19 19 00 00 68 02 01 00 52 15 00 00 76 15 10 02 07 39 01 08 07 79 00 D4 02 02 00 00 03 05 D4 73 01 00 00 03 04"

val labsSettleSwallow4_164 =
    "6F 15 16 13 15 12 10 02 07 39 01 08 07 02 15 19 19 00 00 68 02 01 00 52 15 00 00 76 15 10 02 07 39 01 08 07 79 00 3B 16 01 03 3B 15 01 04 3B 17 01 05 10 06 17 39 01 06 05 37 16 06 17 3B 16 16 03 45 16 16 01 32 F4 35 15 15 02 3B 17 15 00 3B 15 15 01 5E 15 15 0F 6E 15 17 13 15 44 17 15 02 80 44 15 17 03 92 6C 15 15 17 D6 E4 01 00 00 16 15 3B 16 01 03 3B 15 01 04 3B 16 16 06 35 15 15 02 3B 17 15 00 3B 15 15 01 5E 15 15 11 6E 15 17 13 15 45 15 15 07 DB E3 30 15 16 15 B3 C9 00 00 00 15" to
    "7E 7E 7E 7E 7E 7E 10 02 07 39 01 08 07 02 15 19 19 00 00 68 02 01 00 52 15 00 00 76 15 10 02 07 39 01 08 07 79 00 3B 16 01 03 3B 15 01 04 3B 17 01 05 10 06 17 39 01 06 05 37 16 06 17 3B 16 16 03 45 16 16 01 32 F4 35 15 15 02 3B 17 15 00 3B 15 15 01 5E 15 15 0F 6E 15 17 13 15 44 17 15 02 80 44 15 17 03 92 6C 15 15 17 D6 E4 01 00 00 16 15 3B 16 01 03 3B 15 01 04 3B 16 16 06 35 15 15 02 3B 17 15 00 3B 15 15 01 5E 15 15 11 6E 15 17 13 15 45 15 15 07 DB E3 30 15 16 15 B3 C9 00 00 00 15"

// S-v2 @ generator #30010 (the Labs screen toggle driver) +0x295..+0x2BD:
// after the commit, the driver re-asserts the requested value into labsItems
// (CreateClosure #31005 + Call2 - kept), then (stock) loaded the Labs refresh
// callback and YIELDED it. The server re-read returns enabled=false for
// Pro-gated keys and clobbered labsItems/flagsSet; the old fix (yield
// undefined) was worse - see the GenMismatch comment above. S-v2: skip the
// refresh AND turn the yield into a DONE-return (the literal index changes
// 66192=done:false -> 66152=done:true), so the async driver resolves
// immediately and nothing can undo the optimistic state. Server truth is
// re-synced when the Labs screen next mounts. 40-byte pattern, unique.
val labsToggleRefreshSkip_164 =
    "6E 16 17 13 16 3B 15 15 12 6C 16 15 13 39 01 07 0A 10 02 05 39 01 08 05 02 15 19 19 00 00 90 02 01 00 52 15 16 00 76 15" to
    "6E 16 17 13 16 93 16 96 00 96 00 96 00 39 01 07 0A 10 02 05 39 01 08 05 02 15 19 19 00 00 68 02 01 00 52 15 16 00 76 15"

// ===== Airport info upsell popup (trip details -> press an airport) =====
// airportInfoAccess (fn #9132 @0x0064D234, 39 bytes) decides
//   hidden  (!flagEnabled) / upsell (!hasProAccess) / open
// and the trip-details airport row + the AirportInfoSheet route both act on
// it (upsell -> navigate/replace to ProUpgradeSheet = the "Upgrade to Pro"
// popup). The hasProAccess input is subscription.hasFeatureAccess(...) which
// SHOULD be forced true by the context closure site K, but the popup still
// appears on device - so gate the decision function itself: both branch
// instructions are flipped to unconditional jumps (JmpTrue->Jmp, 3B -> 2B +1
// AsyncBreakCheck; JmpFalse->Jmp, 3B -> 2B +1 AsyncBreakCheck) so the
// function always returns 'open'. 'hidden' consumers only lose the
// flag-disabled hiding of the entry row; everything else renders stock.
val airportInfoAccessOpen_164 =
    "89 01 01 45 00 01 00 1E F5 45 01 01 01 E4 F7 B0 09 00 90 00 96 88 76 00 91 00 94 19 01 00 B2 07 01 90 00 DC A3 76 00" to
    "89 01 01 45 00 01 00 1E F5 45 01 01 01 E4 F7 AE 09 7E 90 00 96 88 76 00 91 00 94 19 01 00 AE 03 7E 90 00 DC A3 76 00"
