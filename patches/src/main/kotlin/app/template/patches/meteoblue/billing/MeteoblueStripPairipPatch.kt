package app.template.patches.meteoblue.billing

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.shared.Constants
import app.template.patches.shared.restorePairIpHolders

// meteoblue Weather (com.meteoblue.droid) Cirrus Uncinus 3.1.8+
//
// PairIP hardens the app by moving selected method bodies into a custom
// bytecode VM executed by libpairipcore (native). At cold start the STARTUP
// VM program (assets/XoZ9BFDBBsAoaRXr, ~320 KB) runs from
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
//      (embedded after the magic marker 00 49 41 50 02; dex 035, 15,260
//      bytes, 5 classes). All of its external references resolve against
//      the main DEX (verified).
//   2. The five trampolines are redirected to invoke the hidden
//      implementations directly (instructions PREPENDED; the old reflective
//      body stays as dead code).
//   3. StartupLauncher.launch() returns immediately, so the native VM never
//      runs the startup program (and its native paywall / integrity logic
//      never executes).
//
// IMPORTANT: the ~24 OTHER VM-wrapped methods (BroadcastReceiver.onReceive,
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
        // 0. Restore the 1149 String holder values that only the native VM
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
    }
}
