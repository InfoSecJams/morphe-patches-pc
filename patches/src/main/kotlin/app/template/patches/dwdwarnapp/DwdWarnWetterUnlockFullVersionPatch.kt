package app.template.patches.dwdwarnapp

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.template.patches.shared.Constants.WARNWETTER_COMPATIBILITY
import app.template.patches.shared.firebase.spoofFirebaseCertHashPatch
import app.template.patches.shared.returnEarly
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

// ══════════════════════════════════════════════════════════════════════════════
// DWD WarnWetter — Unlock full version ("Vollversion")
// ══════════════════════════════════════════════════════════════════════════════
//
// The WarnWetter app (Deutscher Wetterdienst) gates all extra content behind
// the "Vollversion": one-time In-App purchase (SKU "<packageName>.vollversion")
// OR a promo/access code ("Zugangscode", e.g. Katastrophenschutz codes) that
// the app verifies against the DWD backend (PromoToken → PromoTokenVerification)
// and stores in the "planb" SharedPreferences as "planb.pcode".
//
// Both unlock paths collapse into ONE boolean gate on the billing-manager
// singleton — everything else derives from it:
//
//   fullVersionGate() == !hasPromoCode() && !hasPurchased()
//
//   5.4.2: a0.x() = !a0.t() && !a0.u()
//   5.5.1: Lyu5.e() = !Lyu5.d() && !prefs.contains("planb.purchased") (inlined)
//
// ~40–50 call sites read exactly this gate: homescreen product tiles
// (HomescreenAdapter), the product tap handler (MainActivity), all three
// widget config activities (current / shortterm / longterm forecast), the
// widget RemoteViews builder, quadrant push registration
// (GpsPushRegistrationManager.registerForQuadrant), StationHostFragment, map
// product overlays, the insights VersionState (FREE / PROMO_CODE / PURCHASED)
// and the "Vollversion kaufen" purchase box.
//
// Forcing the gate to false therefore unlocks the full version in one place —
// with a real promo code entered the behaviour is identical (the gate was
// already false), and on a code-less install all Vollversion products open.
//
// Deliberately NOT patched (see Fingerprints.kt for the full rationale):
//   - hasPromoCode() itself, so the UserType resolver stays honest (a code-less
//     install keeps reporting NORMAL instead of a faked KATSCHUTZ user group in
//     the crowdsourced phenology reports),
//   - the PromoToken server verification / code re-validation in
//     MainActivity.onCreate (faking it would be the sync-poisoning mistake made
//     with Pocket Casts),
//   - the BillingClient purchase flow (harmless either way — the gate never
//     becomes true again).
//
// Depends on the universal "Fix Firebase after re-signing" patch: WarnWetter
// uses Firebase Cloud Messaging for its warning push notifications, and on a
// re-signed APK the Firebase Installations service rejects every FIS auth
// token request ("Firebase Installations Service is unavailable") because the
// X-Android-Cert hash no longer matches the DWD certificate — which surfaced
// as "Push registration failed — Your registration could not be saved on the
// server". With the original cert hash restored the FCM token is issued again
// and push registration succeeds.
//
// Verified against WarnWetter 5.4.2 (versionCode 5425) and 5.5.1 (5515).
// ══════════════════════════════════════════════════════════════════════════════
@Suppress("unused")
val dwdWarnWetterUnlockFullVersionPatch = bytecodePatch(
    name = "Unlock full version",
    description =
        "Unlocks the WarnWetter 'Vollversion' (extra products, widgets and quadrant " +
            "push warnings) by making the full-version gate always report unlocked.",
    default = true,
) {
    compatibleWith(WARNWETTER_COMPATIBILITY)
    dependsOn(spoofFirebaseCertHashPatch)

    execute {
        unlockFullVersion()
    }
}

private fun BytecodePatchContext.unlockFullVersion() {
    val promoCodeGetter = HasPromoCodeFingerprint.method
    val billingManagerType = HasPromoCodeFingerprint.originalClassDef.type
    val billingManager = mutableClassDefBy(billingManagerType)

    fun MutableMethod.invokesSameClassNoArgBoolean(): Boolean =
        implementation?.instructions?.any { ins ->
            ins is ReferenceInstruction && ins.reference is MethodReference &&
                (ins.reference as MethodReference).let { ref ->
                    ref.definingClass == billingManagerType &&
                        ref.parameterTypes.isEmpty() &&
                        ref.returnType == "Z"
                }
        } == true

    // The gate is the only OTHER instance `()Z` method in the billing-manager
    // class that invokes a same-class no-arg boolean (the hasPromoCode /
    // hasPurchased / purchase-acknowledged getters only touch SharedPreferences
    // and never call each other):
    //   5.4.2: a0.x() invokes a0.t() + a0.u()
    //   5.5.1: Lyu5.e() invokes Lyu5.d()
    val fullVersionGate = billingManager.methods.singleOrNull { method ->
        method.returnType == "Z" &&
            method.parameterTypes.isEmpty() &&
            method.name != promoCodeGetter.name &&
            !AccessFlags.STATIC.isSet(method.accessFlags) &&
            method.implementation != null &&
            method.invokesSameClassNoArgBoolean()
    } ?: throw PatchException(
        "Could not locate the WarnWetter full-version gate " +
            "(!hasPromoCode() && !hasPurchased()) in $billingManagerType.",
    )

    fullVersionGate.returnEarly(false)
}
