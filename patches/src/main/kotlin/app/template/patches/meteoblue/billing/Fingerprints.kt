package app.template.patches.meteoblue.billing

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags

// ── meteoblue Weather 3.1.9 (Cirrus Uncinus, versionCode 27052) ───────────────
//
// Since 3.1.x the app ships fully R8-obfuscated (single classes.dex). The old
// non-obfuscated names (BillingRepository, BillingDataSource, getStoreStateFlow,
// kotlinx.coroutines.flow.FlowKt, ...) no longer exist. Obfuscation map
// (verified against the 3.1.9 smali):
//
//   BillingRepository            → Lqm7;   (sole implementor of the
//                                           non-obfuscated interface
//                                           BillingRepositoryInterface)
//   BillingDataSource (backing)  → Lu10;   (per-product StateFlows in the
//                                           D/E HashMaps, keyed by product id)
//   StoreState (sealed base)     → Lc10;   (field a:Z)
//   StoreState.PurchasedOK       → La10;   (ctor <init>(J)V, purchaseDate)
//   StoreState.NotPurchasedOK    → Lz00;   (singleton b)
//   StateFlow / MutableStateFlow → Ldw4;   (factory Lew4;->a(Object)Ldw4;)
//   Flow                         → Lyk1;
//   PurchasableProduct           → Lg20;   (AD_FREE_SUBSCRIPTION constant)
//
// BillingDataSource method → u10 method (3.1.9):
//   getStateFlow(product) StateFlow<StoreState> → u10.e(Lg20;)Lbw4;
//       Source of truth for the per-product purchase state. Returns the
//       (cached) StateFlow from which EVERYTHING downstream is derived:
//       qm7.a (isPurchased) maps it through g10/nf lambdas
//       (instanceof a10 → Boolean) and qm7.n (StoreViewModel) reads it
//       for the store screen UI. Patching e() therefore unlocks both the
//       premium gate and the store screen in one place.
//   getStoreStateFlow(product) Flow<StoreState> → qm7.m(Lg20;)Lyk1;
//       NOT a StoreState flow despite the name: it reads the raw
//       MutableStateFlow from the u10.E HashMap, whose emissions are
//       Integer-mapped downstream (nf branch-2 check-cast Integer). Do NOT
//       patch it with a StoreState value (see UnlockPremiumPatch note).
//
// NOTE: qm7.a itself is deliberately NOT patched — its declared return type
// is the final class Lc20; (a synthetic cold-flow), and a dw4 returned from
// it would fail ART's return-type assignability check. u10.e returns the
// Lbw4; interface, which dw4 implements, so the injection below verifies.
//
// The method names e/m are obfuscated and may change between releases, but
// the signatures below are unique inside their classes (verified in 3.1.9).
//
// ── IsPurchasedFingerprint ─────────────────────────────────────────────────────
//
// Targets: u10.getStateFlow-equivalent (source of the premium gate)
//   Lu10; -> e(Lg20;)Lbw4;
//
// Patching this to emit PurchasedOK unconditionally bypasses the entire
// Google Play Billing gate for every premium feature: qm7.a (isPurchased,
// observed by AppMainViewModel / WebViewViewModel / weather repository)
// maps this exact flow via instanceof a10 → Boolean.
//
object IsPurchasedFingerprint : Fingerprint(
    definingClass = "Lu10;",
    name = "e",
    returnType = "Lbw4;",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    parameters = listOf("Lg20;"),
)

// ── GetStoreStateFlowFingerprint ───────────────────────────────────────────────
//
// Targets: qm7.getStoreStateFlow-equivalent
//   Lqm7; -> m(Lg20;)Lyk1;
//
// Returns the StoreState flow read directly by StoreViewModel to render the
// purchase screen UI (showing "Purchased" vs the buy button).
//
object GetStoreStateFlowFingerprint : Fingerprint(
    definingClass = "Lqm7;",
    name = "m",
    returnType = "Lyk1;",
    accessFlags = listOf(AccessFlags.PUBLIC),
    parameters = listOf("Lg20;"),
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
//             └─ VMRunner.invoke("XoZ9BFDBBsAoaRXr", null)
//                  └─ libpairipcore executeVM() — the 320 KB VM bytecode in
//                     assets/XoZ9BFDBBsAoaRXr performs the anti-tamper /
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
// through. That hidden DEX is extracted from the VM asset (embedded at offset
// 287982, magic-prefixed) and shipped via extendWith; the five stubs are
// redirected to invoke the hidden implementations DIRECTLY. launch() is then
// no-op'ed so the native VM (and its native anti-tamper / paywall logic)
// never runs at startup. The 24 OTHER VM programs (receiver / AsyncTask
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
