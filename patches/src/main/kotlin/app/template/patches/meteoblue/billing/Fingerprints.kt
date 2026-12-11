package app.template.patches.meteoblue.billing

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags

// ── meteoblue Weather 3.1.12 (Cirrus Uncinus, versionCode 27055) ──────────────
//
// Since 3.1.x the app ships fully R8-obfuscated (single classes.dex). The old
// non-obfuscated names (BillingRepository, BillingDataSource, getStoreStateFlow,
// kotlinx.coroutines.flow.FlowKt, ...) no longer exist. Obfuscation map
// (verified against the 3.1.12 smali; R8 renames rotate between releases):
//
//   BillingRepository            → Lv30;   (sole implementor of the
//                                           non-obfuscated interface
//                                           BillingRepositoryInterface)
//   BillingDataSource (backing)  → Lh30;   (per-product StateFlow cache in the
//                                           h LinkedHashMap, keyed by product id;
//                                           BillingClient in field b)
//   StoreState (sealed base)     → La30;   (abstract, boolean field a)
//   StoreState.PurchasedOK       → Ly20;   (ctor <init>(J)V, purchaseDate —
//                                           the state the premium gate checks)
//   StoreState.NotPurchasedOK    → Lx20;   (singleton)
//   StoreState.BillingError      → Ls20;   (ctor <init>(String) message;
//                                           error singletons Lt20;/Lu20;/Lv20;,
//                                           abstract base Lz20;)
//   MutableStateFlow impl        → Lc65;   (factory Ld65;->a(Object)Lc65;)
//   StateFlow (w/ scope)         → Lea4;   (StateFlow interface La65;)
//   Flow                         → Lfn1;
//   PurchasableProduct           → Lx30;   (enum; sole constant a = AD_FREE)
//
//   NOTE: the r20/q20(Verified(Set))/o20/p20 hierarchy is a SEPARATE
//   entitlement state machine (user-level state, not the billing gate);
//   it is NOT part of the purchase flow and must not be patched.
//
// BillingDataSource method → h30 method (3.1.12):
//   getStateFlow(product) StateFlow<StoreState> → h30.a(Lx30;)La65;
//       Source of truth for the per-product purchase state. Returns the
//       (cached) StateFlow from which EVERYTHING downstream is derived:
//       v30.a (isPurchased) awaits its first emission via the t30/q30 cold
//       flow (instanceof q20 → ownedProducts.contains(productId) → Boolean)
//       and v30.g (StoreViewModel read) combines it for the store screen UI.
//       Patching a() therefore unlocks both the premium gate and the store
//       screen in one place — exactly like 3.1.9's u10.e.
//   NOTE (v1.3.15 analog): v30.b (the 3.1.9 qm7.b analog) builds its purchase
//       snapshot via the c30 coroutines calling h30.d(...) directly (BillingClient
//       query) — it never routes through h30.a, same as in 3.1.9 where qm7.b
//       never called u10.e. It is deliberately left unpatched: on a re-signed
//       build its billing query simply fails and yields NotVerified, which the
//       entitlement path handles gracefully.
//   getStoreStateFlow(product) Flow → v30.f(Lx30;)Lfn1;
//       NOT a StoreState flow despite the name: it reads the raw z54.h map
//       flow whose stateIn initial value is Integer 0 (StoreViewModel ctor)
//       and whose emissions are Integer-mapped downstream. Do NOT patch it
//       with a StoreState value (see UnlockPremiumPatch note).
//
// NOTE: v30.a itself is deliberately NOT patched — its declared return type
// is the final class Lq30; (a synthetic cold-flow holder), and an ea4/c65
// returned from it would fail ART's return-type assignability check. h30.a
// returns the La65; interface, which c65 implements, so the injection below
// verifies.
//
// The method name a is obfuscated and may change between releases, but the
// signature below is unique inside h30 (verified in 3.1.12).
//
// ── IsPurchasedFingerprint ─────────────────────────────────────────────────────
//
// Targets: h30.getStateFlow-equivalent (source of the premium gate)
//   Lh30; -> a(Lx30;)La65;
//
// Patching this to emit PurchasedOK(purchaseDate) unconditionally bypasses
// the entire Google Play Billing gate for every premium feature: v30.a
// (isPurchased, observed by AppMainViewModel / WebViewViewModel / weather
// repository) maps this exact flow via the pg lambda
// (check-cast a30 → instanceof y20 → Boolean).
//
object IsPurchasedFingerprint : Fingerprint(
    definingClass = "Lh30;",
    name = "a",
    returnType = "La65;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf("Lx30;"),
)

// ── GetStoreStateFlowFingerprint ───────────────────────────────────────────────
//
// Targets: v30.getStoreStateFlow-equivalent
//   Lv30; -> f(Lx30;)Lfn1;
//
// Returns the raw flow read directly by StoreViewModel/AppMainViewModel —
// INTEGER-mapped (stateIn initial value 0x0, see UnlockPremiumPatch). Kept
// for documentation/verification only; no patch consumes it (removed in
// v1.3.15 and still removed in v1.5.x).
//
object GetStoreStateFlowFingerprint : Fingerprint(
    definingClass = "Lv30;",
    name = "f",
    returnType = "Lfn1;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf("Lx30;"),
)

// ── PairIP licensecheck fingerprints ──────────────────────────────────────────
//
// The com.pairip.* classes are NOT obfuscated (they survive R8), so these
// fingerprints are stable across meteoblue releases.
//
// Kill chain of the "Get this app from Play" / "To continue using meteoblue
// weather & radar maps, get it on Google Play" remediation dialog:
//
//   Application.attachBaseContext / LicenseContentProvider.insert
//     └─ LicenseClient.checkLicense(Context)            ← entry point
//         └─ initializeLicenseCheck()
//             ├─ performLocalInstallerCheck()           ← installer != com.android.vending → fail
//             └─ bindToLicensingService → checkLicenseInternal → processResponse
//                 └─ handleError(LicenseCheckException)
//                     ├─ startPaywallActivity(PendingIntent)  ← Play-rendered paywall dialog
//                     └─ scheduleAppShutdown()          ← closes the app afterwards
//
// All of these are no-op'd for defence in depth: even if a future build adds a
// new entry point into the license flow, the dialog can no longer be shown and
// the app can no longer shut itself down.
//
object CheckLicenseFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    name = "checkLicense",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    parameters = listOf("Landroid/content/Context;"),
)

object PerformLocalInstallerCheckFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    name = "performLocalInstallerCheck",
    returnType = "Z",
    parameters = listOf(),
)

object StartPaywallActivityFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    name = "startPaywallActivity",
    returnType = "V",
    parameters = listOf("Landroid/app/PendingIntent;"),
)

object ScheduleAppShutdownFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    name = "scheduleAppShutdown",
    returnType = "V",
    parameters = listOf(),
)

object HandleErrorFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    name = "handleError",
    returnType = "V",
    parameters = listOf("Lcom/pairip/licensecheck/LicenseCheckException;"),
)

// ── PairIP startup / integrity fingerprints ───────────────────────────────────
//
// The manifest Application class is com.pairip.application.Application (extends
// MeteoblueApplication). Execution order at cold start:
//
//   1. MeteoblueApplication.<clinit>            (runs during super <init>)
//        └─ StartupLauncher.launch()            ← NATIVE VM startup program
//             └─ VMRunner.invoke("5lFFSqT7xBxmn8mH", null)  // 3.1.12; name rotates per release
//                  └─ libpairipcore executeVM() — the 320 KB VM bytecode in
//                     assets/5lFFSqT7xBxmn8mH (3.1.12) performs the anti-tamper /
//                     license check NATIVELY and pops the Play paywall dialog
//                     BEFORE any Java license code ever runs.
//   2. Application.attachBaseContext
//        ├─ SignatureCheck.verifyIntegrity()    ← throws SignatureTamperedException
//        │                                        on a re-signed APK
//        └─ LicenseClient.checkLicense()        ← Java-side chain (no-op'd above)
//
// v1.3.14 (Strip PairIP): the startup program's ONLY irreplaceable effect is
// defining five hidden lifecycle classes (MeteoblueApplication$c2020060317,
// MainActivity$c2020060317..320) and wiring the reflective Method fields
// (YBDTAplBXyGS / AwRqQxiCkQ) that the visible lifecycle stubs dispatch
// through. That hidden DEX is extracted from the VM asset (after the magic
// marker 00 49 41 50 02; 15,760 bytes in 3.1.12) and shipped via extendWith;
// the five stubs are
// redirected to invoke the hidden implementations DIRECTLY. launch() is then
// no-op'ed so the native VM (and its native anti-tamper / paywall logic)
// never runs at startup. The 25 OTHER VM programs (receiver / AsyncTask
// method bodies, which exist ONLY as VM bytecode) keep running through
// VMRunner untouched.
//
object LicenseActivityOnStartFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseActivity;",
    name = "onStart",
    returnType = "V",
    parameters = listOf(),
)

object ShowErrorDialogFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseActivity;",
    name = "showErrorDialog",
    returnType = "V",
    parameters = listOf(),
)

object ShowPaywallAndCloseAppFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseActivity;",
    name = "showPaywallAndCloseApp",
    returnType = "V",
    parameters = listOf(),
)

object VerifyIntegrityFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/SignatureCheck;",
    name = "verifyIntegrity",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    parameters = listOf("Landroid/content/Context;"),
)

// v1.3.12: verifySignatureMatches(String)Z has ZERO Java callers — it is the
// JNI callback that libpairipcore invokes natively to validate the signing
// certificate of the INSTALLED package against the Play cert hashes baked into
// the class (expectedSignature / expectedLegacyUpgradedSignature). On a
// re-signed (patched) APK it returns false and the NATIVE pairipcore layer
// triggers the "Get this app from Play" paywall — which is why the dialog
// survived v1.3.11 even though every Java-side path was neutered. Forcing it
// to return true makes the native integrity check pass while the VM program
// keeps performing its essential app initialisation.
object VerifySignatureMatchesFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/SignatureCheck;",
    name = "verifySignatureMatches",
    returnType = "Z",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    parameters = listOf("Ljava/lang/String;"),
)

// v1.3.13: initializeLicenseCheck()V has ZERO Java callers — like
// verifySignatureMatches it is a JNI entry point invoked directly by
// libpairipcore. It is the ONE remaining trigger of the "Get this app from
// Play" paywall: with licenseCheckState == CHECK_REQUIRED it either runs the
// local installer check or binds the Google Play licensing service
// (initiateFreshLicensingServiceConnection) — and the Play service's verdict
// (rendered via PendingIntent by the Play Store app itself) is what pops the
// paywall, completely outside the APK. Replacing its body with
// "licenseCheckState = FULL_CHECK_OK; return" both severs the Play round-trip
// and leaves the state sane for any other JNI reader.
object InitializeLicenseCheckFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    name = "initializeLicenseCheck",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = listOf(),
)

// v1.3.13: handleTrialEnd()V also has no Java callers (JNI/reachable from the
// VM). It sets licenseCheckState back to CHECK_REQUIRED and opens a FRESH
// Play licensing service connection — a second life for the paywall. Kill it.
object HandleTrialEndFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    name = "handleTrialEnd",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PROTECTED),
    parameters = listOf(),
)

// v1.3.13: the single choke point that binds the Google Play licensing
// service (all five call sites are inside LicenseClient). Neutering it makes
// a Play round-trip — and therefore a Play-rendered paywall — impossible,
// regardless of which entry point (Java or JNI) is used.
object InitiateFreshLicensingServiceConnectionFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseClient;",
    name = "initiateFreshLicensingServiceConnection",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PRIVATE),
    parameters = listOf("Z"),
)

// v1.3.13: validates the JWS signature of the Play licensing service response
// (public static, so potentially JNI-reachable too). With the service never
// bound this is unreachable, but neutering it costs nothing and removes the
// last code path that can raise a LicenseCheckException.
object ValidateResponseFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseResponseHelper;",
    name = "validateResponse",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC),
    parameters = listOf("Landroid/os/Bundle;", "Ljava/lang/String;"),
)

// v1.3.13: LicenceActivity self-termination helpers — belt and braces so the
// license activity can never close the app even if some unforeseen path
// reaches it.
object CloseAppFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseActivity;",
    name = "closeApp",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PRIVATE),
    parameters = listOf(),
)

object ExitAppFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/licensecheck/LicenseActivity;",
    name = "exitApp",
    returnType = "V",
    accessFlags = listOf(AccessFlags.PROTECTED),
    parameters = listOf(),
)

// ── Strip PairIP fingerprints ────────────────────────────────────────────────
//
// launch() is "public static declared-synchronized" in 3.1.9 — do NOT pin
// accessFlags (Morphe flag matching requires exact sets).
object StartupLauncherLaunchFingerprint : Fingerprint(
    definingClass = "Lcom/pairip/StartupLauncher;",
    name = "launch",
    returnType = "V",
    parameters = listOf(),
)

// The five visible lifecycle methods are reflective trampolines: they box
// their parameters into Object[] and call Method.invoke on a static field
// that only the native VM populates. Each redirects to the corresponding
// hidden implementation (shipped via extendWith):
//
//   MeteoblueApplication.onCreate()      → YBDTAplBXyGS.RKdqJLG
//     → MeteoblueApplication\$c2020060317.onCreate(Application)V
//   MainActivity.onCreate(Bundle)        → YBDTAplBXyGS.zOzasWedlk
//     → MainActivity\$c2020060317.onCreate(MainActivity, Bundle)V
//   MainActivity.onDestroy()             → AwRqQxiCkQ.OKlTavfDzP
//     → MainActivity\$c2020060318.onDestroy(MainActivity)V
//   MainActivity.onResume()              → AwRqQxiCkQ.EInFeVtjmavNI
//     → MainActivity\$c2020060319.onResume(MainActivity)V
//   MainActivity.onStop()                → YBDTAplBXyGS.OeBJLmLeWFrB
//     → MainActivity\$c2020060320.onStop(MainActivity)V
object MeteoblueApplicationOnCreateStubFingerprint : Fingerprint(
    definingClass = "Lcom/meteoblue/droid/MeteoblueApplication;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf(),
)

object MainActivityOnCreateStubFingerprint : Fingerprint(
    definingClass = "Lcom/meteoblue/droid/view/MainActivity;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)

object MainActivityOnDestroyStubFingerprint : Fingerprint(
    definingClass = "Lcom/meteoblue/droid/view/MainActivity;",
    name = "onDestroy",
    returnType = "V",
    parameters = listOf(),
)

object MainActivityOnResumeStubFingerprint : Fingerprint(
    definingClass = "Lcom/meteoblue/droid/view/MainActivity;",
    name = "onResume",
    returnType = "V",
    parameters = listOf(),
)

object MainActivityOnStopStubFingerprint : Fingerprint(
    definingClass = "Lcom/meteoblue/droid/view/MainActivity;",
    name = "onStop",
    returnType = "V",
    parameters = listOf(),
)
