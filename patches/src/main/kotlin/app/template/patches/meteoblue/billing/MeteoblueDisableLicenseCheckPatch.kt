package app.template.patches.meteoblue.billing

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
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
// Fix (v1.3.11 — "run the VM, blindfold the dialog"):
//
// v1.3.9/v1.3.10 no-op'ed StartupLauncher.launch() — and the app stopped
// starting altogether. Reason: the startup program assets/XoZ9BFDBBsAoaRXr is
// NOT merely a license check. Its string table references MainActivity$c…
// synthetics, MeteoblueApplication$c…, WeatherDatabase,
// DashboardCardPreferenceManager, OldWidgetUpdateService and billing wiring —
// the VM program performs ESSENTIAL APP INITIALISATION natively before
// attachBaseContext. Skipping it leaves the app dead.
//
// So launch() now runs UNTOUCHED and the dialog is killed at the last Java
// choke point instead:
//   0. StartupLauncher.launch()     → UNPATCHED (the VM program must run)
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
// through VMRunner.invoke(), and the startup program itself now runs too.
//
//   6. LicenseActivity.onStart()    → super.onStart(); finish(); return
//      (whoever detects the failed check — the native VM program via
//      Intent/ComponentName or the Java chain — ends up launching
//      com.pairip.licensecheck.LicenseActivity, whose onStart() shows the
//      paywall ("Get this app from Play") or an error dialog. Finishing the
//      activity right after super.onStart() means no dialog can EVER appear,
//      regardless of which path started it.)
//   7. showErrorDialog() / showPaywallAndCloseApp() → return-void
//      (belt & braces: the two dialog builders themselves)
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
        // ── LicenseActivity: the dialog itself ─────────────────────────────
        // v1.3.11: launch() is intentionally NOT patched any more — the VM
        // startup program performs essential app initialisation (skipping it
        // in v1.3.9/v1.3.10 left the app unable to start). Instead the dialog
        // is killed here: LicenseActivity.onStart() dispatches on the
        // "activitytype" extra to showPaywallAndCloseApp() (the "Get this app
        // from Play" paywall) or showErrorDialog(). super.onStart() first
        // keeps Android's SuperNotCalledException check happy, then finish()
        // closes the activity before any dialog is inflated.
        LicenseActivityOnStartFingerprint.method.addInstructions(
            0,
            """
                invoke-super {p0}, Landroid/app/Activity;->onStart()V
                invoke-virtual {p0}, Landroid/app/Activity;->finish()V
                return-void
            """.trimIndent(),
        )

        // Defence in depth: the two dialog builders can never show anything
        // even if some other path reaches them.
        ShowErrorDialogFingerprint.method.returnEarly()
        ShowPaywallAndCloseAppFingerprint.method.returnEarly()

        // Signature check: throws SignatureTamperedException on a re-signed
        // APK, which would crash the app at attachBaseContext.
        VerifyIntegrityFingerprint.method.returnEarly()

        // v1.3.12 — THE ACTUAL FIX for the surviving "Get this app from Play"
        // dialog: libpairipcore calls SignatureCheck.verifySignatureMatches()
        // via JNI with the installed package's signing certificate. On a
        // re-signed APK it returned false and the NATIVE layer popped the
        // Play paywall — unreachable from Java, hence immune to every v1.3.11
        // no-op. Force it to true so the native integrity check passes.
        VerifySignatureMatchesFingerprint.method.returnEarly(true)

        // ── v1.3.13 — seal the LAST surviving trigger ─────────────────────
        // initializeLicenseCheck()V has ZERO Java callers: it is a JNI entry
        // point invoked directly by libpairipcore (same pattern as
        // verifySignatureMatches). With licenseCheckState == CHECK_REQUIRED
        // it BINDS the Google Play licensing service, whose verdict arrives
        // asynchronously and is rendered by the Play Store app itself via a
        // PendingIntent — a surface no amount of Java-side no-ops can touch.
        // Replace the body with:
        //     licenseCheckState = FULL_CHECK_OK;
        //     return;
        // which both severs the Play round-trip at its source and leaves the
        // state enum sane for any other JNI reader (e.g. checkTrialStatus).
        InitializeLicenseCheckFingerprint.method.addInstructions(
            0,
            """
                sget-object v0, Lcom/pairip/licensecheck/LicenseClient${'$'}LicenseCheckState;->FULL_CHECK_OK:Lcom/pairip/licensecheck/LicenseClient${'$'}LicenseCheckState;

                sput-object v0, Lcom/pairip/licensecheck/LicenseClient;->licenseCheckState:Lcom/pairip/licensecheck/LicenseClient${'$'}LicenseCheckState;

                return-void
            """.trimIndent(),
        )

        // handleTrialEnd()V (also JNI-reachable) resets the state to
        // CHECK_REQUIRED and opens a FRESH Play licensing connection — a
        // second life for the paywall. Kill it.
        HandleTrialEndFingerprint.method.returnEarly()

        // The single choke point that binds the Play licensing service (all
        // five call sites are inside LicenseClient). With it neutered, a Play
        // round-trip — and thus a Play-rendered paywall — is impossible no
        // matter which entry point (Java or JNI) is used.
        InitiateFreshLicensingServiceConnectionFingerprint.method.returnEarly()

        // Response validation of the (now never-arriving) Play verdict; also
        // public static, i.e. potentially JNI-reachable. Cheap insurance.
        ValidateResponseFingerprint.method.returnEarly()

        // LicenseActivity can never terminate the app, whatever happens.
        CloseAppFingerprint.method.returnEarly()
        ExitAppFingerprint.method.returnEarly()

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
