package app.template.patches.meteoblue.billing

import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.shared.returnEarly
import app.template.patches.shared.Constants.METEOBLUE_COMPATIBILITY

// ══════════════════════════════════════════════════════════════════════════════
// meteoblue — Disable PairIP license check ("Get this app from Play" dialog)
// ══════════════════════════════════════════════════════════════════════════════
//
// Symptom: on startup the patched app shows
//   "Get this app from Play"
//   "To continue using meteoblue weather & radar maps, get it on Google Play"
// and refuses to continue.
//
// Root cause: meteoblue 3.1.x ships Google's PairIP anti-tamper framework.
// com.pairip.application.Application.attachBaseContext() (and
// LicenseContentProvider.insert()) call LicenseClient.checkLicense(context),
// which runs performLocalInstallerCheck() — on a sideloaded / repatched install
// the installer is not com.android.vending, so PairIP contacts the Play
// licensing service and pops the Play-rendered paywall dialog above, then shuts
// the app down (scheduleAppShutdown).
//
// Fix (defence in depth — the whole remediation chain is neutralised):
//   1. checkLicense()               → return-void  (never contact Play at all)
//   2. performLocalInstallerCheck() → return-true  (pretend installed from Play)
//   3. handleError()                → return-void  (no remediation on failure)
//   4. startPaywallActivity()       → return-void  (dialog can never be shown)
//   5. scheduleAppShutdown()        → return-void  (app can never close itself)
//
// This patch is pulled in as a dependency of "Unlock Premium", so it always
// runs whenever the premium unlock is applied — even if the user's saved patch
// selection in the Manager predates this patch.
//
// Note: com.pairip.SignatureCheck.verifyIntegrity() is intentionally left
// intact — it does not block the repatched app (startup proceeds past it).
// The com.pairip VM (VMRunner / libpairipcore) is also left intact because
// ~20 app classes execute VM-protected methods; gutting it would break them.
//
@Suppress("unused")
val meteoblueDisableLicenseCheckPatch = bytecodePatch(
    name = "Disable Play license check",
    description =
        "Removes the PairIP 'Get this app from Play' startup dialog by disabling " +
            "the whole LicenseClient remediation chain.",
    default = true,
) {
    compatibleWith(METEOBLUE_COMPATIBILITY)

    execute {
        // Entry point: never contact the Google Play licensing service.
        CheckLicenseFingerprint.method.returnEarly()

        // Local check: pretend the app was installed from Google Play.
        PerformLocalInstallerCheckFingerprint.method.returnEarly(true)

        // Failure handling: never run remediation.
        HandleErrorFingerprint.method.returnEarly()

        // The dialog itself: never show the Play paywall.
        StartPaywallActivityFingerprint.method.returnEarly()

        // And never close the app after a failed check.
        ScheduleAppShutdownFingerprint.method.returnEarly()
    }
}
