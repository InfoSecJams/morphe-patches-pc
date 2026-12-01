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
// Fix (defence in depth — every entry point is neutralised):
//   0. StartupLauncher.launch()     → return-void  (the native VM startup
//      program "XoZ9BFDBBsAoaRXr" never runs — THIS is what popped the dialog;
//      it executes natively from MeteoblueApplication.<clinit>, i.e. BEFORE
//      attachBaseContext, which is why pure Java-side no-ops were not enough)
//   0b. SignatureCheck.verifyIntegrity() → return-void  (would otherwise throw
//      SignatureTamperedException on the re-signed APK and crash the app)
//   1. checkLicense()               → return-void  (never contact Play at all)
//   2. performLocalInstallerCheck() → return-true  (pretend installed from Play)
//   3. handleError()                → return-void  (no remediation on failure)
//   4. startPaywallActivity()       → return-void  (dialog can never be shown)
//   5. scheduleAppShutdown()        → return-void  (app can never close itself)
//
// The rest of the PairIP VM (VMRunner / libpairipcore) stays INTACT: ~20 app
// classes (receivers, maplibre networking, ads) execute VM-protected methods
// through VMRunner.invoke(), and those programs are separate from the startup
// program. Only the startup program is skipped.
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
        // ── StripPairip: kill the native startup program ──────────────────
        // Runs from MeteoblueApplication.<clinit> (also AppComponentFactory /
        // CoreComponentFactory <clinit>) BEFORE any Java license code. The VM
        // program performs the anti-tamper + license check natively and pops
        // the Play paywall dialog. No-op'ing launch() disables it for ALL
        // four call sites at once.
        StartupLauncherLaunchFingerprint.method.returnEarly()

        // Signature check: throws SignatureTamperedException on a re-signed
        // APK, which would crash the app at attachBaseContext.
        VerifyIntegrityFingerprint.method.returnEarly()

        // ── Java-side LicenseClient remediation chain ─────────────────────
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
