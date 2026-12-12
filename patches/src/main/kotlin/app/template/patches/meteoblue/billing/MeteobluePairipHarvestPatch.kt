package app.template.patches.meteoblue.billing

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.template.patches.shared.Constants.METEOBLUE_COMPATIBILITY

// ══════════════════════════════════════════════════════════════════════════════
// meteoblue — PairIP string-holder HARVEST (pass-1, dev utility, default off)
// ══════════════════════════════════════════════════════════════════════════════
//
// The native startup VM (assets/XoZ9BFDBBsAoaRXr → StartupLauncher.launch())
// decrypts ~1150 strings and writes them into obfuscated static String holder
// fields app-wide via JNI (e.g.
// com.google.android.gms.ads.internal.util.client.Btz.jhwCgdLvcMQBHr.DIANU).
// "Strip PairIP protection" skips the VM, so those fields would stay null and
// the first reader (androidx WorkManagerInitializer.<clinit> during the
// ContentProvider phase) crashes with an NPE.
//
// READ-ONLY REFLECTIVE STRATEGY (zero footprint inside the VM's reach):
//
// On the real arm64 test device the VM SIGSEGVs (SEGV_ACCERR, tamper-trap
// signature) whenever the harvest build deviates from the proven v1.3.13 —
// both the async-thread variant AND the minimal-sync variant died. The
// remaining suspects were (a) android:debuggable=true (classic anti-debug
// trap) and (b) injected mbDump() methods inside the 36 holder classes —
// exactly the classes the VM fills via JNI. This variant removes BOTH:
//
//   - the manifest is NOT debuggable (plain production manifest),
//   - NO holder class is touched in any way,
//   - the dump is done by reflection from one helper class shipped in its
//     own dex (mbharvest/Dumper): Class.forName + getDeclaredField + get(null)
//     over the 1150 known orphan fields (targets baked into the dex),
//   - output goes to LOGCAT (tag PAIRIP_STRINGS) — readable on a non-rooted
//     device without any manifest change,
//   - StartupLauncher.launch() is untouched: the VM runs synchronously in
//     MeteoblueApplication.<clinit> and completes BEFORE attachBaseContext,
//   - only ONE existing method is modified: pairip Application
//     attachBaseContext gets dumpRound() + spawn() at its end (run AFTER the
//     VM has completed; round 1 already has the real values).
//
// Capture (run right after opening the app, wait ~45 s):
//   adb logcat -G 16M          # before launching, if possible
//   adb logcat -d -s PAIRIP_STRINGS > stubdump.txt
// The "=== round done, fields=1150" marker ends each round; the LAST value
// per field wins. /tmp/opencode/stubdump_to_tsv.py filters the last values
// into patches/src/main/resources/meteoblue/depairip_strings.tsv, which
// "Strip PairIP protection" consumes via shared restorePairIpHolders().
//
// NOTE: on an x86_64 emulator the VM can NEVER complete (its memfd JIT
// SIGSEGVs under the Berberis arm64 translation and the fills happen in the
// program's epilogue), so harvesting requires a NATIVE arm64 device.
//
// HISTORY: harvest1 (async VM + placeholder bake + holder-class mbDump
// methods + debuggable + killPairIpForLogging) and harvest2 (sync VM + same
// holder methods + debuggable + production license neuters) both captured
// nothing — the VM trapped before/at attachBaseContext on the device.
//
@Suppress("unused")
val meteobluePackagingNoopPatch = resourcePatch(
    name = "Harvest: packaging-only no-op (pass-1)",
    description = "Touches nothing — exercises only the CLI repackage/sign path. " +
        "Dev diagnostic: if the VM still crashes with ONLY this enabled, the trigger " +
        "is packaging, not patch content.",
    default = false,
) {
    compatibleWith(METEOBLUE_COMPATIBILITY)
    execute { }
}

@Suppress("unused")
val meteoblueHarvestDebuggablePatch = resourcePatch(
    name = "Harvest: debuggable manifest (pass-1)",
    description = "Sets android:debuggable=true. Dev utility — NOT used by the current " +
        "reflective harvest (the VM traps on debuggable); kept for future diagnostics.",
    default = false,
) {
    compatibleWith(METEOBLUE_COMPATIBILITY)
    execute {
        document("AndroidManifest.xml").use { doc ->
            val app = doc.getElementsByTagName("application").item(0) as? org.w3c.dom.Element
                ?: error("<application> not found")
            app.setAttribute("android:debuggable", "true")
        }
    }
}

@Suppress("unused")
val meteobluePairipHarvestPatch = bytecodePatch(
    name = "Harvest PairIP strings (pass-1)",
    description = "Runs the PairIP VM untouched and reflectively dumps every orphan " +
        "string holder's value to logcat (tag PAIRIP_STRINGS) — no holder class is " +
        "modified. Dev utility — disable after harvesting.",
    default = false,
) {
    compatibleWith(METEOBLUE_COMPATIBILITY)
    dependsOn(
        // The production-tested v1.3.13 neuter set (verifyIntegrity no-op,
        // verifySignatureMatches=true, initializeLicenseCheck=FULL_CHECK_OK,
        // paywall/dialog entry points no-op'd).
        meteoblueDisableLicenseCheckPatch,
        // Deliberately NOT meteoblueHarvestDebuggablePatch — debuggable is a
        // suspect for the VM's tamper trap.
    )
    extendWith("meteoblue/mbharvest.dex")

    execute {
        // ── Dump in pairip Application.attachBaseContext, BEFORE checkLicense
        //
        // Order in this method (original smali):
        //   setContext → verifyIntegrity → checkLicense → super.attachBaseContext
        //
        // The VM has fully completed by the time attachBaseContext runs (it
        // executes synchronously in MeteoblueApplication.<clinit>, triggered
        // when the Application class is instantiated), so every position here
        // works — EXCEPT after checkLicense: on a resigned install the real
        // license check inside checkLicense calls System.exit(0) ~1 s in and
        // nothing after it ever executes (proven on device 2026-12-08: dump
        // placed at the end captured zero lines).
        //
        // Round 1 (synchronous) captures all 1150 fields; Dumper.spawn()
        // schedules 2 more rounds at 10 s intervals for late fillers.
        val app = mutableClassDefByOrNull("Lcom/pairip/application/Application;")
            ?: error("com.pairip.application.Application not found")
        val attach = app.methods.first { it.name == "attachBaseContext" }
        val impl = attach.implementation ?: error("attachBaseContext has no implementation")
        // Index 2 = right before the LicenseClient.checkLicense invoke
        // (verified: 0=setContext, 1=verifyIntegrity, 2=checkLicense,
        // 3=invoke-super, 4=return-void in the original smali).
        val checkLicenseIdx = 2
        if (impl.instructions.count() != 5) {
            error("unexpected attachBaseContext shape (${impl.instructions.count()} insns)")
        }
        attach.addInstructions(
            checkLicenseIdx,
            """
            invoke-static {}, Lmbharvest/Dumper;->dumpRound()V
            invoke-static {}, Lmbharvest/Dumper;->spawn()V
            """.trimIndent() + "\n",
        )
        println("[MBHarvest] reflective dumper wired before checkLicense in attachBaseContext")
    }
}
