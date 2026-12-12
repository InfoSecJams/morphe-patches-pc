package app.template.patches.thescore.shared

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.shared.firebase.spoofFirebaseCertHashPatch
import app.template.patches.thescore.shared.Constants.EXTENSION_BUNDLE
import app.template.patches.thescore.shared.Constants.EXTENSION_PACKAGE

internal object ApplicationOnCreateFingerprint : Fingerprint(
    definingClass = "Lcom/fivemobile/thescore/ScoreApplication;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf(),
)

/**
 * Adds the extension code and gives it the application context before anything else runs.
 *
 * Also always fixes Firebase Installations for the re-signed APK: theScore's Firebase
 * API key is restricted to the stock certificate SHA-1, so without the X-Android-Cert
 * spoof, firebaseinstallations.googleapis.com returns 403 and FCM has no token — which
 * silently kills ALL push notifications (server-side "send test notification" returns
 * 201 but nothing is delivered).
 */
internal val sharedExtensionPatch = bytecodePatch {
    dependsOn(spoofFirebaseCertHashPatch)

    extendWith(EXTENSION_BUNDLE)

    execute {
        ApplicationOnCreateFingerprint.method.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, $EXTENSION_PACKAGE/Utils;->setContext(Landroid/content/Context;)V"
        )
    }
}

/**
 * Makes `isPatchIncluded()` of an extension class return true, so the settings screen
 * only shows settings of patches that were applied.
 */
internal fun BytecodePatchContext.setExtensionIsPatchIncluded(extensionClass: String) {
    mutableClassDefBy(extensionClass).methods.single { it.name == "isPatchIncluded" }.addInstructions(
        0,
        """
            const/4 v0, 0x1
            return v0
        """
    )
}
