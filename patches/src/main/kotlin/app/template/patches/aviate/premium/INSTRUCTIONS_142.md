# Aviate Premium Patch — 1.1.0 → 1.4.2 Port (FINAL, verified)

## Result

Version 1.4.2 (versionCode=219, per the XAPK manifest). Three unique, byte-
length-preserving byte patterns were located in the 1.4.2 bundle and stored in
`AviatePremiumPatch_142.kt`; `Constants.kt` AVIATE_COMPATIBILITY now targets
`1.4.2 / 219`. All three patterns were verified programmatically: each occurs
exactly once in `aviate-1.4.2/extracted/assets/index.android.bundle`, and each
replacement is the same length as its pattern (mandatory — Hermes bytecode is
not recompiled; the SHA-1 footer is the only thing the patcher recomputes).
A full dry-run patch of a copy of the bundle (find → uniqueness check →
copy-in → SHA-1 recompute) succeeded.

## Why the 1.1.0 patterns cannot be reused

| 1.1.0 pattern | role | occurrences in 1.4.2 bundle |
|---|---|---|
| `96 02 6E 0A 08 01 02 3B` | SubscriptionProvider isPro seed | 375 (and only `96 02` prefix matches at all) |
| `34 04 00 89 01 01 3B 03` | refresh-callback no-op | 0 |
| `89 01 01 45 02 01 00 D1 B1 90 03 0E` | computeIsPro → true | 0 |
| `93 03 93 00 89 05 01 45` | isProUser → true | 0 |

The subscription module was restructured: `SubscriptionProvider` is now
fn #7814, its useState initializer is `hydrateSubscriptionData` (fn #7811)
which returns an entire entitlement-snapshot object (built via
`NewObjectWithBufferLong` shape 1055/65957 with `PutOwnBySlotIdx` for
`isPro`, `is_admin`, `grandfathered`, …) — so the old "flip one
LoadConstFalse seed" trick no longer applies.

## The method used (reusable for future versions)

1. Disassemble both bundles with hermes-dec (`hbcdump`) →
   `bundle.disasm/instruction.hasm` + `metadata.json`.
2. In the hasm, find the target function by its `Function<name>####` header
   (names are resolved from the string table by hermes-dec).
3. Read `metadata.json['functionHeaders'][fnIndex]` →
   `offset` (absolute file offset) and `bytecodeSizeInBytes`.
4. Cut the function's bytes out of the bundle and pick a window that is
   **unique in the whole bundle** (`bundle.count(window) == 1`). Start with the
   first N bytes; extend the window length until it is unique.
5. Compose the replacement:
   - `LoadConstTrue r0` = `95 00`, `LoadConstUndefined r0` = `93 00`,
     `Ret r0` = `76 00` (HBC v98).
   - Keep every byte after the 4 replaced bytes verbatim so the length is
     unchanged (unreachable tail bytes are harmless as long as no jump target
     lands inside them — checked for fn #16932: all its jumps are ≥ +6 from
     the patched window start).
6. Verify `count == 1` and equal lengths, then patch via the existing
   `hermesPatch {}` helper (`patches/.../shared/HermesPatch.kt`), which
   enforces uniqueness and recomputes the v>74 SHA-1 trailer automatically.

## Final 1.4.2 patch set

Bundle file: `assets/index.android.bundle` (HBC v98, instOffset = 0x427424).

### 1. refreshCallbackNoop — closure fn #16932 @ file 0x6F3C3C (bc 0x32C578)

Replaces the useCallback closure that recomputes the entitlement snapshot and
stores `isPro` into context state. Returning undefined immediately stops the
"free" snapshot from ever overwriting the pro state.

```
pattern : 89 04 02 93 00 D5 06 04 00 04 04 34   (12 B, ×1)
replace : 93 00 76 00 00 D5 06 04 00 04 04 34   (LoadConstUndef r0; Ret r0)
```

### 2. effectiveNativeAccess → true — closure fn #23615 @ file 0x79E8C5 (bc 0x3D7201)

The 1.4.2 analogue of computeIsPro: the selector resolved by every Pro
consumer through `useSubscription()` / `useProEntitlement()`. It loads
`ctx.effectiveNativeAccess` and returns it. The whole 42-byte body is used as
the window because the first 4 bytes alone appear 474 times.

```
pattern : 34 03 01 3B 02 03 09 93 00 6C 02 02 00 34 04 00 3B 04 04 01
          6E 04 04 00 02 3B 03 03 0A 45 02 02 00 1F E2 6E 01 03 00 02 76 00   (42 B, ×1)
replace : 95 00 76 00 <original bytes 4..41 unchanged>              (LoadConstTrue r0; Ret r0)
```

### 3. isProUser → true — fn #7483 @ file 0x5784E3 (bc 0x1B0E1F)

Offline AsyncStorage path (widget / native bridge), same role as in 1.1.0.

```
pattern : 93 03 93 06 93 00 93 01   (8 B, ×1)
replace : 95 00 76 00 93 00 93 01   (LoadConstTrue r0; Ret r0)
```

## Where this lives

- Patch code (patterns as top-level vals, ready to drop into the
  `hermesPatch { ... }` call): `morphe-patches-pc/patches/src/main/kotlin/app/template/patches/aviate/premium/AviatePremiumPatch_142.kt`.
  The active `AviatePremiumPatch.kt` still carries the 1.1.0 patterns — swap
  its `setOf(...)` block with the three `_142` vals to patch 1.4.2 (the other
  three patches in that file use smali fingerprints against the Java/Kotlin
  layer and need no changes).
- Helper: `morphe-patches-pc/patches/src/main/kotlin/app/template/patches/shared/HermesPatch.kt`.
- Compatibility target updated: `Constants.kt` → `AVIATE_COMPATIBILITY` = 1.4.2 / 219.

## Helper scripts created during analysis (workspace root)

- `find_aviate_142_patterns.py`, `search_patterns_in_bundle.py`,
  `find_aviate_offsets_142.py`, `find_patterns_in_has_m.py` — pattern hunting /
  verification utilities.

## How to test

1. Build: `cd morphe-patches-pc && ./gradlew :app:assembleDebug` (or the
   patches module used by your CI).
2. Run the patcher against the 1.4.2 APK. If any pattern fails, the helper
   throws `Hermes pattern not found / not unique` with the hex — that means
   the exact 1.4.2 build differs; re-run step 4 of the method above on that
   build's bundle.
