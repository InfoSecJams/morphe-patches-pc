package app.template.patches.meteoblue.billing

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.shared.Constants
import app.template.patches.shared.clearBody
import app.template.patches.shared.restorePairIpHolders
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

// meteoblue Weather (com.meteoblue.droid) Cirrus Uncinus 3.1.8+
//
// PairIP hardens the app by moving selected method bodies into a custom
// bytecode VM executed by libpairipcore (native). At cold start the STARTUP
// VM program (assets/5lFFSqT7xBxmn8mH in 3.1.12 — the name rotates between
// releases, read from StartupLauncher.<clinit>, ~300 KB) runs from
// android.app.AppComponentFactory.<clinit> → StartupLauncher.launch() →
// VMRunner.invoke(). Besides anti-tamper / license plumbing it DECODES AND
// DEFINES five hidden classes that carry the REAL lifecycle bodies:
//
//   MeteoblueApplication$c2020060317.onCreate(Application)V
//   MainActivity$c2020060317.onCreate(MainActivity, Bundle)V
//   MainActivity$c2020060318.onDestroy(MainActivity)V
//   MainActivity$c2020060319.onResume(MainActivity)V
//   MainActivity$c2020060320.onStop(MainActivity)V
//
// The visible lifecycle methods in the main DEX are reflective trampolines:
// they box their arguments and call Method.invoke on static fields
// (YBDTAplBXyGS.RKdqJLG / .zOzasWedlk / .OeBJLmLeWFrB,
// kotlinx/serialization/json/internal/pM/AwRqQxiCkQ.OKlTavfDzP /
// .EInFeVtjmavNI) that ONLY the native VM populates via JNI. That is why
// simply no-op'ing launch() (v1.3.9 / v1.3.10) killed the app: onCreate
// dereferenced a null Method.
//
// Strategy (v1.3.14 "Strip PairIP"):
//
//   1. extendWith ships the hidden DEX extracted from the startup VM asset
//      (embedded after the magic marker 00 49 41 50 02; dex 035, 15,760
//      bytes, 5 classes). All of its external references resolve against
//      the main DEX (verified).
//   2. The five trampolines are redirected to invoke the hidden
//      implementations directly (instructions PREPENDED; the old reflective
//      body stays as dead code).
//   3. StartupLauncher.launch() returns immediately, so the native VM never
//      runs the startup program (and its native paywall / integrity logic
//      never executes).
//
// IMPORTANT: the ~25 OTHER VM-wrapped methods (BroadcastReceiver.onReceive,
// AsyncTask.doInBackground, ...) have real bodies that exist ONLY as VM
// bytecode inside their own assets. VMRunner therefore stays fully intact —
// those programs keep executing natively exactly as before. Only the
// STARTUP program is skipped, and only because its irreplaceable effect
// (defining the five hidden classes + wiring the Method fields) is now
// reproduced statically above.
//
@Suppress("unused")
val meteoblueStripPairipPatch = bytecodePatch(
    name = "Strip PairIP protection",
    description = "Skips the PairIP native startup VM program and restores real app " +
        "initialisation by shipping the VM-encrypted lifecycle classes and redirecting " +
        "the reflective lifecycle stubs. Required for the app to start on 3.1.8+.",
    default = true,
) {
    compatibleWith(Constants.METEOBLUE_COMPATIBILITY)
    extendWith("meteoblue/pairip-hidden.dex")

    execute {
        // 0. Restore the 1489 String holder values that only the native VM
        //    used to populate (harvested from the unmodified Play-signed app:
        //    helper app loads the original base.apk + split via a custom
        //    PathClassLoader, runs StartupLauncher.launch() with the original
        //    libpairipcore, then reflects all orphan fields; i81->g is null
        //    in the original and is therefore left as the stub's null).
        //    Without this the first holder reader NPEs
        //    (WorkManagerInitializer.<clinit>).
        restorePairIpHolders("meteoblue")

        // 1. Never run the native startup VM program.
        //
        // launch() is declared-synchronized; prepending return-void is safe
        // (method-level synchronization is enforced by the runtime, and the
        // monitor-enter/exit inside the old body becomes dead code).
        StartupLauncherLaunchFingerprint.method.addInstructions(
            0,
            """
                return-void
            """.trimIndent(),
        )

        // 2. Redirect the five reflective trampolines to the hidden
        //    implementations shipped via extendWith.
        MeteoblueApplicationOnCreateStubFingerprint.method.addInstructions(
            0,
            """
                invoke-static {p0}, Lcom/meteoblue/droid/MeteoblueApplication${'$'}c2020060317;->onCreate(Lcom/meteoblue/droid/MeteoblueApplication;)V
                return-void
            """.trimIndent(),
        )

        MainActivityOnCreateStubFingerprint.method.addInstructions(
            0,
            """
                invoke-static {p0, p1}, Lcom/meteoblue/droid/view/MainActivity${'$'}c2020060317;->onCreate(Lcom/meteoblue/droid/view/MainActivity;Landroid/os/Bundle;)V
                return-void
            """.trimIndent(),
        )

        MainActivityOnDestroyStubFingerprint.method.addInstructions(
            0,
            """
                invoke-static {p0}, Lcom/meteoblue/droid/view/MainActivity${'$'}c2020060318;->onDestroy(Lcom/meteoblue/droid/view/MainActivity;)V
                return-void
            """.trimIndent(),
        )

        MainActivityOnResumeStubFingerprint.method.addInstructions(
            0,
            """
                invoke-static {p0}, Lcom/meteoblue/droid/view/MainActivity${'$'}c2020060319;->onResume(Lcom/meteoblue/droid/view/MainActivity;)V
                return-void
            """.trimIndent(),
        )

        MainActivityOnStopStubFingerprint.method.addInstructions(
            0,
            """
                invoke-static {p0}, Lcom/meteoblue/droid/view/MainActivity${'$'}c2020060320;->onStop(Lcom/meteoblue/droid/view/MainActivity;)V
                return-void
            """.trimIndent(),
        )

        // 3. Skip the widget-migration startService in MainActivity.onCreate.
        //
        //    The hidden MainActivity$c2020060317.onCreate calls startService
        //    on OldWidgetUpdateService whenever SP_LAST_VERSION_NUMBER < 26900
        //    (widget migration for pre-3.1.x installs). On a cold fresh start
        //    the uid is still classified "background" at that instant, and
        //    BackgroundServiceStartNotAllowedException kills the app before
        //    the UI shows. This reproduces with the UNMODIFIED Play build of
        //    BOTH 3.1.9 and 3.1.12 on Android 17 (crash-loop on every fresh
        //    install launched from shell/monkey; the same code path also
        //    exists in the 3.1.9 release this bundle shipped before).
        //
        //    The synthetic wrapper MainActivity.startService$(Context, Intent)
        //    ComponentName has exactly one caller (the hidden onCreate) and
        //    its ComponentName result is DISCARDED there, so no-op'ing the
        //    wrapper simply skips the migration service — safe, because a
        //    re-signed install cannot carry old widgets or old data anyway.
        //    Found by signature + body content, not by the rotated R8 name.
        val startServiceWrapper =
            mutableClassDefBy("Lcom/meteoblue/droid/view/MainActivity;").methods.first { m ->
                AccessFlags.STATIC.isSet(m.accessFlags) &&
                    m.parameterTypes == listOf(
                        "Landroid/content/Context;",
                        "Landroid/content/Intent;",
                    ) &&
                    m.returnType == "Landroid/content/ComponentName;" &&
                    m.implementation?.instructions?.any { ins ->
                        ins is ReferenceInstruction &&
                            (ins.reference as? MethodReference)?.let { r ->
                                r.definingClass == "Landroid/content/Context;" &&
                                    r.name == "startService"
                            } == true
                    } == true
            }
        startServiceWrapper.clearBody()
        startServiceWrapper.addInstructions(
            0,
            """
                const/4 v0, 0x0
                return-object v0
            """.trimIndent(),
        )
    }
}
