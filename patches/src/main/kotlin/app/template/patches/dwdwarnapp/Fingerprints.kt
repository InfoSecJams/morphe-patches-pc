package app.template.patches.dwdwarnapp

import app.morphe.patcher.Fingerprint

// ── DWD WarnWetter (de.dwd.warnapp) ───────────────────────────────────────────
//
// Unlock model (verified in 5.4.2 / 5.5.1, both fully R8-obfuscated):
//
//   * The "Vollversion" (full version, one-time In-App purchase, SKU
//     "<packageName>.vollversion") and the promo/access-code unlock
//     ("Zugangscode" — e.g. Katastrophenschutz codes, verified server-side via
//     PromoToken/PromoTokenVerification and persisted to the "planb"
//     SharedPreferences as "planb.pcode") end up in the SAME place: a single
//     boolean gate in the billing-manager singleton class:
//
//       hasFullVersion() == !hasPromoCode() && !hasPurchased()
//
//     Every one of the ~40–50 gated call sites (homescreen products,
//     HomescreenAdapter, MainActivity product tap handler, all three widget
//     config activities, widget RemoteViews builder, quadrant push
//     registration, StationHostFragment, map product tiles, …) reads exactly
//     this gate.
//
//   * The gate is NOT reachable by name or class (both obfuscated and rotated
//     between 5.4.2 and 5.5.1: a0.t()/a0.x() → Lyu5.d()/Lyu5.e(); in 5.5.1 R8
//     even inlined the SharedPreferences read of "planb.purchased" INTO the
//     gate, while 5.4.2 keeps it in a separate hasPurchased() getter).
//
//   * Stable anchors instead:
//       - const-string "planb.pcode" (promo-code SharedPreferences key) —
//         appears in exactly one no-arg boolean method per build: the
//         hasPromoCode() getter (5.4.2 a0.t / 5.5.1 Lyu5.d). It also lives in
//         MainActivity paths and the code-store/clear helpers, but those all
//         take parameters or return void/String.
//       - The billing-manager CLASS holding that method also holds the
//         "planb.purchased" key and the BillingClient wiring.
//
// The gate method itself is then found structurally at patch time (see
// DwdWarnWetterUnlockFullVersionPatch): the only other instance `()Z` method
// in the class that invokes at least one same-class no-arg boolean method
// (5.4.2 x() calls t()+u(), 5.5.1 e() calls d()). The hasPromoCode getter
// itself never calls a same-class ()Z method (it only does
// SharedPreferences.contains), so the match is unique in both builds.
//
// Deliberately NOT patched:
//   - hasPromoCode() — leaving it honest keeps the UserType resolver
//     (getStoredUserType() ?: hasPromoCode() ? KATSCHUTZ : NORMAL) honest too:
//     code-less installs stay NORMAL and the crowdsourced phenology report
//     upload keeps reporting the real user group instead of a faked
//     "KATSCHUTZ".
//   - the PromoToken server verification (MainActivity.onCreate re-verifies
//     the stored code on every launch and clears it when the server says
//     invalid) — with the gate forced to false this no longer matters, and
//     faking the verification response would be the sync-poisoning mistake
//     made with Pocket Casts.
//
// ── HasPromoCodeFingerprint ───────────────────────────────────────────────────
//
// Targets the hasPromoCode() getter inside the billing-manager singleton:
//   5.4.2: Lde/dwd/warnapp/util/a0;->t()Z
//   5.5.1: Lyu5;->d()Z
//
// Used ONLY to locate the enclosing class; the gate method is derived
// structurally from it at patch time.
internal val HasPromoCodeFingerprint = Fingerprint(
    returnType = "Z",
    parameters = emptyList(),
    strings = listOf("planb.pcode"),
)
