package app.template.patches.meteoblue.billing

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.removeInstructions
import app.morphe.patcher.patch.bytecodePatch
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
// com.pairip.application.Application.attachBaseContext() calls
//   LicenseClient.checkLicense(context)
// which binds to the Google Play licensing service. On a sideloaded /
// repatched install the account is "unlicensed", so PairIP launches
// LicenseActivity with the remediation dialog above.
//
// Fix: no-op checkLicense() so the licensing service is never contacted and
// the dialog is never shown. The pairip package is not obfuscated, so this
// fingerprint is stable across releases.
//
// Note: com.pairip.SignatureCheck.verifyIntegrity() is intentionally left
// intact — it does not block the repatched app (the app reaches the license
// dialog, i.e. startup proceeds past it).
//
@Suppress("unused")
val meteoblueDisableLicenseCheckPatch = bytecodePatch(
    name = "Disable Play license check",
    description =
        "Removes the PairIP 'Get this app from Play' startup dialog by no-oping " +
            "LicenseClient.checkLicense().",
    default = true,
) {
    compatibleWith(METEOBLUE_COMPATIBILITY)

    execute {
        CheckLicenseFingerprint.method.apply {
            removeInstructions(0, instructions.count())
            addInstructions(0, "return-void")
        }
    }
}
