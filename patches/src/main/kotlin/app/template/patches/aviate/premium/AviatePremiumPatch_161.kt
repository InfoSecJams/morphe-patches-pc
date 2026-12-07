/**
 * 1.6.1 (versionCode=231) Hermes-bytecode pattern set for the Aviate Premium patch.
 *
 * Bundle: assets/index.android.bundle - HBC v98, 10,952,344 bytes.
 * Every pattern below was verified to appear EXACTLY ONCE in the 1.6.1 bundle
 * and every replacement is byte-length preserving.
 *
 * Same site structure as 1.5.1 (see AviatePremiumPatch_151.kt). Differences:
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
 *   B  0x5FB86F  fn #8063  isFeatureGated         (50 bytes)
 *   C  0x5FB8A1  fn #8064  isGrandfatheredFeature (50 bytes)
 *   E  0x5E314F  fn #7655  isProUser              (AsyncStorage / widget path)
 *   F  0x85E545  fn #25275 effectiveNativeAccess  (selector read by useSubscription)
 *   G  0x5CE10E  fn #6841  deriveNativeSubscriptionActive (35 bytes)
 *   H/I/J        fn #8054  hydration snapshot fields
 *   K  0x85E7FE  fn #25281 SubscriptionContext hasFeatureAccess closure
 *   L1 0x67DB5E  fn #10622 TripCard       -> always TripCardCompact
 *   L2 0x6806BD  fn #10635 SharedTripCard -> always TripCardCompact
 *   M  0x65B9D0  fn #10129 canChangeLabsFeature -> always true (Labs switches)
 *   N1/N2        fn #9592  add-flight date picker past window stretched x24
 *   O1/O2/O3     fn #25208/#29005 setLabsEnabled -> treat every server
 *                response as a successful 204 AND resolve to the requested
 *                value instead of the post-write server re-read (Labs
 *                switches stick; v1.3.15 shipped O1/O2 only, which was not
 *                enough - the generator's final value is a GET /flags re-read
 *                that stays false for Pro-gated keys)
 *
 * Former site A (hasFeatureAccess/hasFeatureFlag stub @0x556C8E forced true)
 * was REMOVED: force-enabling every flag switched on experimental wrappers
 * (broken expressive trip card). Flag behaviour is now stock.
 *
 * Resulting behaviour: isProUser()/isFeatureGated()/isGrandfatheredFeature()/
 * effectiveNativeAccess()/deriveNativeSubscriptionActive() and the hydration
 * snapshot + context gates all return true; trip cards always render the
 * stable compact variant.
 *
 * NOTE: the subscription refresh callback (fn #17772 @0x79E59B) is deliberately
 * LEFT UNPATCHED. It is synchronous and returns a boolean that the startup
 * gate treats as "saved session verified"; no-op'ing it made every existing-
 * account login fail with "Aviate couldn't verify your saved session right
 * now." and froze the welcome-screen buttons. The server-side snapshot it
 * writes is harmless because every reader of that snapshot is patched above.
 */
package app.template.patches.aviate.premium

// A (REMOVED): the hasFeatureAccess()/hasFeatureFlag() shared stub
//    (fn #8060/61/62 @0x556C8E, "96 00 76 00 99 02") is deliberately no longer
//    forced to true. Forcing EVERY feature flag on also enabled experimental /
//    half-finished wrappers (e.g. the 'backend.radar_redesign' flag family),
//    which rendered the broken expressive trip card. Stock flag behaviour is
//    restored; Pro unlocking is fully covered by sites B-K below.

// B. isFeatureGated(featureId) -> true. Whole 50-byte body required for
//    uniqueness; rebuilt as LoadConstTrue r0, Ret r0 + LoadConstFalse padding.
val isFeatureGated_161 =
    "41 01 01 00 00 00 89 02 01 37 01 00 02 34 02 00 3B 03 02 00 44 02 03 00 82 84 01 01 76 45 6E 01 02 03 01 B0 07 01 96 00 76 00 45 01 01 01 28 9F 76 01" to
    "95 00 76 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// C. isGrandfatheredFeature(featureId) -> true.
val isGrandfatheredFeature_161 =
    "41 01 01 00 00 00 89 02 01 37 01 00 02 34 02 00 3B 03 02 00 44 02 03 00 82 84 01 01 77 45 6E 01 02 03 01 B0 07 01 96 00 76 00 45 01 01 01 B8 A2 76 01" to
    "95 00 76 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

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

// H/I/J. hydrateSubscriptionData (fn #8054 @0x5FB4FB) snapshot path: the three
//    GetById loads that copy the SERVER entitlement fields into the React state
//    object are forced to true, so the hydrated state itself is Pro:
//      H  +0xC7  GetById r8, r6, 'activeWhenVerified' -> PutOwnBySlotIdx slot 1 (isPro)
//      I  +0xD1  GetById r8, r6, 'grandfathered'      -> PutOwnBySlotIdx slot 2 (isGrandfathered)
//      J  +0xDB  GetById r8, r6, 'enterprise'         -> PutOwnBySlotIdx slot 3 (isEnterprise)
//    Without these, screens that read the RAW state (isPro / isGrandfathered /
//    isEnterprise straight off useSubscription(), not via hasFeatureAccess)
//    still see false and show the "Upgrade to Pro" sheet.
//    Each GetById is SIX bytes in HBC v98 (0x45 = opcode, Reg8 dst, Reg8 obj,
//    UInt8 propIdx, UInt16 stringId LE) and is replaced by the equally long
//    "LoadConstTrue r8; Mov r8, r8; AsyncBreakCheck" (0x95 08 / 0x10 08 08 /
//    0x7E, a benign 1-byte poll) - instruction-aligned, no dead-code padding.
//    The trailing stringId high byte (B6/A2/B4) is part of the pattern.
//    Patterns include preceding bytes for uniqueness (each occurs exactly once
//    in the bundle); I/J use only 4 context bytes because a 6-byte window would
//    overlap the previously replaced H region (hermesPatch applies
//    replacements sequentially).
//    HBC v98: 0x10 Reg8,Reg8 = Mov.
val hydrateIsPro_161 =
    "00 00 75 60 06 00 45 08 06 06 19 B6" to
    "00 00 75 60 06 00 95 08 10 08 08 7E"

val hydrateIsGrandfathered_161 =
    "52 04 08 01 45 08 06 07 B7 A2" to
    "52 04 08 01 95 08 10 08 08 7E"

val hydrateIsEnterprise_161 =
    "52 04 08 02 45 08 06 08 97 B4" to
    "52 04 08 02 95 08 10 08 08 7E"

// K. SubscriptionContext hasFeatureAccess closure (fn #25281 @0x85E7FE, 75
//    bytes, created by closure factory #17777): reads isEnterprise / isPro /
//    isGrandfathered from the context ENVIRONMENT (the React state object) and
//    ORs them. Even with H/I/J in place this is patched too so every gate
//    routed through the context (e.g. the ProUpgradeSheet / layover-map
//    destination resolver) returns true regardless of state timing.
//    First 7 bytes (GetParentEnvironment r1, 0; LoadFromEnvironment r2, r1, 0)
//    become "LoadConstTrue r0; Ret r0" padded with LoadConstFalse r0 +
//    AsyncBreakCheck so the replacement ends exactly on the original
//    instruction boundary at offset 7; the rest is dead code kept verbatim so
//    the body stays instruction-aligned. 16-byte prefix is unique in the bundle.
val contextHasFeatureAccess_161 =
    "34 01 00 3B 02 01 00 45 01 02 00 0B 91 B0 09 01" to
    "95 00 76 00 96 00 7E 45 01 02 00 0B 91 B0 09 01"

// L1/L2. TripCard (fn #10622 @0x67DB5E) and SharedTripCard (fn #10635
//    @0x6806BD): both select the card variant with
//      GetByIndex r2, r2, 0   ; arr[0] = useMMKVBoolean('compact_cards')[0]
//      ...
//      JmpTrue r2 -> TripCardCompact branch
//    'compact_cards' defaults to unset/falsy, so 1.6.1 ships the EXPERIMENTAL
//    TripCardExpressive renderer by default - which is the broken/unresponsive
//    card. Flipping the GetByIndex index operand 0 -> 1 yields the MMKV SETTER
//    (always truthy), so the JmpTrue is always taken and the proven
//    TripCardCompact renderer is used unconditionally.
//    The 45-byte patterns span body offsets 0x30..0x5C and diverge only in the
//    final jsx GetByIdShort string-id byte (0x77 vs 0x76), making each unique
//    in the bundle while both contain the target byte at pattern offset 0x0D.
val tripCardCompact_161 =
    "72 8B 00 01 6F 02 02 01 05 00 5E 02 02 00 5E 05 03 04 6E 05 04 01 05 44 05 05 02 A8 B0 26 02 5E 02 03 06 6E 02 04 01 02 45 07 02 03 77" to
    "72 8B 00 01 6F 02 02 01 05 00 5E 02 02 01 5E 05 03 04 6E 05 04 01 05 44 05 05 02 A8 B0 26 02 5E 02 03 06 6E 02 04 01 02 45 07 02 03 77"

val sharedTripCardCompact_161 =
    "72 8B 00 01 6F 02 02 01 05 00 5E 02 02 00 5E 05 03 04 6E 05 04 01 05 44 05 05 02 A8 B0 26 02 5E 02 03 06 6E 02 04 01 02 45 07 02 03 76" to
    "72 8B 00 01 6F 02 02 01 05 00 5E 02 02 01 5E 05 03 04 6E 05 04 01 05 44 05 05 02 A8 B0 26 02 5E 02 03 06 6E 02 04 01 02 45 07 02 03 76"

// ===== Site M: Labs screen - canChangeLabsFeature (fn #10129 @ 0x65B9D0, 127 bytes) =====
// The Labs settings rows (incl. 'radar' and 'flight_labels', both requiresPro +
// grandfatheredAccess) disable their Switch via Not(canChangeLabsFeature(...)).
// The stock body checks feature!='other', newValue!=defaultValue, proOnly ->
// isPro, and finally Number(APP_BUILD_NUMBER) >= feature.minVersionCode - the
// minVersionCode gate is what greys Radar / Flight Labels out even with the
// Pro gates already forced true elsewhere. The ENTIRE 127-byte body is
// replaced with LoadConstTrue r0; Ret r0 (dead code padded LoadConstFalse):
// a prefix-only replacement desyncs instruction boundaries (byte 0x0F of the
// original starts a 6-byte GetById crossing the patch edge, crashing
// hermes-dec at fn #10130), so the whole body must stay self-consistent.
val labsCanChange_161 =
    "89 03 01 45 02 03 00 B6 8D B0 72 02 89 04 02 45 02 03 01 60 8D D3 62 04 02 45 04 03 02 E5 F5 13 02 04 B0 15 04 45 05 03 03 C0 E0 13 04 05 B2 06 05 89 04 03 10 02 04 B2 3E 02 34 04 00 3D 05 48 05 05 04 1D 00 3B 06 04 00 3B 04 04 01 5E 04 04 00 93 01 6E 04 06 01 04 45 04 04 05 1B E1 6E 04 05 01 04 45 03 03 06 BF F3 94 01 D1 06 03 01 97 03 1D 02 04 03 76 02 95 01 76 01 96 01 76 01" to
    "95 00 76 00 89 00 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00"

// ===== Sites N1/N2: manual add-flight date picker past window (fn #9592) =====
// The add-flight sheet builds its calendar validRange as
//   startDate = new Date(Date.now() - maxPastDays * 86400000)
//   endDate   = new Date(Date.now() + 63072000000)          // +2 years
// with maxPastDays ~= 180, capping manual adds at the last 6 months.
// Scaling the day->ms constant from 86,400,000 to 2,073,600,000 (= x24, the
// largest product that still fits a signed Imm32) stretches the past window
// to ~4320 days (~11.8 years) - effectively "as far back as possible" -
// without touching any control flow. Each 20-byte pattern spans
// Call1(Date.now) + LoadConstInt + Mul + Sub + CreateThisForNew and is unique
// in the bundle; only the 4 Imm32 bytes change.
//   N1 @ fn offset 0x22BB (startDate), N2 @ fn offset 0x2331 (endDate branch).
val manualAddPastWindowA_161 =
    "6C 16 16 17 8C 02 00 5C 26 05 21 02 18 02 26 50 16 02 86 16" to
    "6C 16 16 17 8C 02 00 A0 98 7B 21 02 18 02 26 50 16 02 86 16"

val manualAddPastWindowB_161 =
    "6C 17 17 19 8C 00 00 5C 26 05 21 00 18 00 26 50 17 00 86 17" to
    "6C 17 17 19 8C 00 00 A0 98 7B 21 00 18 00 26 50 17 00 86 17"

// ===== Sites O1/O2: Labs toggle PUT /flags/ completion (async helper fn @0x8DBB9F,
// driven by the setLabsEnabled closure #25208) =====
// Toggling a Labs feature PUTs /flags/<key>; the completion state then does
//   if (!resp.ok) throw Error('Could not update Labs feature (' + status + ')')
//   commitCallback(); if (resp.status !== 204) parseFlagEntry(resp.json())
// For Pro-gated keys the server answers 403, so the throw lands in the
// caller's catch which rolls the optimistic switch back and toasts - the
// switch flashes on and instantly reverts. Two length-preserving edits make
// ANY response behave like a genuine 204 OK:
//   O1 @ fn offset 0x0231 (abs 0x8DBDD0): GetById r8, r7, 'ok'
//       -> LoadConstTrue r8 + 4x AsyncBreakCheck (1-byte) padding.
//   O2 @ fn offset 0x0296 (abs 0x8DBE35): GetByIdShort r9, r7, 'status'
//       -> LoadConstUInt8 r9, 204 + 2x AsyncBreakCheck padding.
// The commit callback (env slot 10, fed the auth session generation) still
// runs exactly as on a real success, the generator terminates via the normal
// state-5 -> done:true path, and parseFlagEntry is never reached on error
// bodies. Non-Pro keys already succeed server-side; for them only the
// redundant parseFlagEntry call is skipped. Patterns include surrounding
// context for uniqueness (each verified to occur exactly once).
val labsFlagOkAlways_161 =
    "3B 07 07 04 45 08 07 09 00 83 3B 07 01 04 B0 40 08" to
    "3B 07 07 04 95 08 7E 7E 7E 7E 3B 07 01 04 B0 40 08"

val labsFlagStatus204_161 =
    "3B 07 07 04 44 09 07 06 C0 8B 07 CC D3 52 09 07" to
    "3B 07 07 04 8B 09 CC 7E 7E 8B 07 CC D3 52 09 07"

// O3 @ fn offset 0x006A (abs 0x8DBC09), async generator fn #29005 @0x8DBB9F
// (1358 bytes, the body of setLabsEnabled). The 0x28d "commit callback" is
// actually assertSession; the awaited call at 0x2f8 is a GET /flags re-read
// (getValues, module env5[0]). The generator's FINAL resolved value is the
// server truth of the re-read:
//   state 5 body (0x62): LoadFromEnvironment r7, r1, 4   (locals env)
//                        LoadFromEnvironment r7, r7, 0   (flag key)
//                        GetByVal           r9, r0, r7   (flags[key])
//                        LoadConstTrue      r7; StrictEq r10, r9, r7
// i.e. "does the server now report the flag enabled". For Pro-gated keys the
// server never persisted, so even with O1/O2 the helper resolves FALSE. The
// Labs toggle handler then calls applyFeatureFlagState(flag, false, ctx),
// which DELETES the key from the entitlement snapshot's featureFlags set
// (switch reverts) and throws 'Could not persist Labs feature state' ->
// 'screens.labs.update_failed' toast + optimistic rollback.
// Fix: resolve to the REQUESTED value instead of server truth. env1[1] is the
// captured `value` argument (prologue state 0 copies env1[0..2] into the
// locals env slots 0..2 and never reassigns env1[0..2]):
//   GetByVal r9, r0, r7  (5D 09 00 07) -> LoadFromEnvironment r9, r1, 1
// Same length (4 bytes). Enable -> true (applyFeatureFlagState adds the key,
// handler passes, switch sticks); disable -> false (key deleted, correct).
// Unconditional LoadConstTrue would corrupt disable (it would re-ADD the key).
// Both Labs handlers (two setLabsEnabled call sites in screens.labs) share
// this one helper, so one edit covers both. Pattern spans the 18 bytes from
// 0x62 through the StrictEq and occurs exactly once.
val labsFlagResolveRequested_161 =
    "3B 07 01 04 3B 07 07 00 5D 09 00 07 95 07 17 0A 09 07" to
    "3B 07 01 04 3B 07 07 00 3B 09 01 01 95 07 17 0A 09 07"

// P @ fn #26419 (151 bytes, 1 param) @0x0087B3BE - the Labs screen's
// subscribeAuthSessionGeneration listener (closure #26419, created in the
// Labs screen's useEffect #19864). Device test of O3 (v1.5.1) showed the
// toggle commit now succeeds (no toast), but ~1s later the switch silently
// reverts. Cause: this listener fires on ANY auth-session-generation bump
// (advanceAuthSessionGeneration - e.g. the session-owner validator's
// 'quarantined_unproven_owner' path, which the toggle's network activity can
// trigger) and WIPES all Labs state:
//   genRef.current++; setLabsItems([]); setFlagsSet(new Set());
//   setX(null); setY(null); setZ(false); ...
//   if (fetchWrapper.token) refreshLabs();   // re-syncs server truth = OFF
// Since the switch value is flagsSet.has(flag), the wipe + server re-sync is
// the revert. The toggle handler itself commits AFTER its awaited refresh,
// so only this listener can revert post-commit.
// Fix: no-op the whole listener. Legit auth changes are covered because the
// Labs screen re-fetches on mount (useEffect #19866) and unmounts on logout;
// keeping stale Labs state across a generation bump is harmless here and is
// strictly better than having every toggle silently undone.
// Replacement: LoadConstUndefined r0; Ret r0, padded with complete
// instructions (LoadConstFalse r0 x72 + LoadParam r2,1) to keep hermes-dec
// instruction-aligned. Whole 151-byte body used as the pattern (verified
// unique; the 16-byte prefix is unique but ends mid-instruction).
val labsAuthWipeNoop_161 =
    "34 02 00 3B 04 02 11 44 03 04 00 37 2E 03 03 4A 04 03 00 37 00 3B 04 02 07 93 00 08 03 00 00 6E 03 04 00 03 3B 04 02 0B 3D 03 48 03 03 01 22 00 86 05 03 02 10 07 05 6B 03 03 01 88 03 05 03 6E 03 04 00 03 3B 03 02 0D 94 01 6E 03 03 00 01 3B 03 02 0F 6E 03 03 00 01 3B 03 02 09 96 01 6E 03 03 00 01 3B 03 02 08 6E 03 03 00 01 34 03 01 3B 04 03 00 3B 03 03 01 5E 03 03 0F 6E 03 04 00 03 44 03 03 03 80 44 03 03 04 F0 B2 0B 03 3B 02 02 12 6C 02 02 00 76 00" to
    "93 00 76 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 96 00 89 02 01"

// S @ generator #29246 (the Labs screen toggle driver, 2499 bytes @0x008F0F93),
// post-commit block at +0x288..+0x299. Device test of P (v1.5.2) still showed
// Radar reverting immediately. Root cause: after the commit succeeds, the
// generator re-asserts the requested value into labsItems
// (setLabsItems(items.map(#30500)) - the Call2 kept in the pattern), then loads
// the Labs refresh callback (env13[18] -> #26417: await
// featureFlagsApi.getLabs(); setLabsItems(serverItems)) and YIELDS that
// promise. The server re-read returns enabled=false for Pro-gated keys
// (server-side non-persistence), so labsItems is clobbered the moment the
// flow finishes: O3 fixed the re-read INSIDE setLabsEnabled, P removed the
// auth-generation WIPE listener, but this UI-level refresh was still live.
// Fix: replace the refresh fetch+call (LoadFromEnvironment r21, env13, 18;
// Call1 r22 = r21(undefined)) with LoadConstUndefined r22 plus LoadConstFalse
// r0 padding. The generator then yields undefined, the async driver resolves
// immediately, the cleanup (env13[19](flag,false) -> flagsSet.delete) runs,
// and the post-commit optimistic value sticks. Server truth is still re-synced
// when the Labs screen next mounts (useEffect #19866 -> #26417), so the stale
// window is bounded and matches the P rationale (stale Labs state across a
// generation bump is harmless). 13-byte pattern verified unique.
val labsToggleRefreshSkip_161 =
    "6E 16 17 13 16 3B 15 15 12 6C 16 15 13" to
    "6E 16 17 13 16 93 16 96 00 96 00 96 00"
