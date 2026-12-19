# Patches

> Generated from `patches-list.json` — **v1.8.0** (`main`) · **27 patches** across **9 apps** · back to [README](README.md)

---

## Aviate (me.highest.aviate)

**Supported versions:** `1.4.2` `1.5.1` `1.6.1 (1)` `1.6.4 (2)`

| Patch | Details |
|---|---|
| **Unlock Pro** | Unlocks Aviate Pro and Lifetime Pro by patching the Hermes JS subscription gate. |

---

## FlightAware (com.flightaware.android.liveFlightTracker)

**Supported versions:** `5.16.1`

| Patch | Details |
|---|---|
| **Unlock Ad-Free** | Forces FlightAware ad-free subscribed state. |

---

## Flightsky (com.live.flight.tracker)

**Supported versions:** `1.7.1`

| Patch | Details |
|---|---|
| **Unlock Premium** | Unlocks premium features in app. |

---

## meteoblue Weather (com.meteoblue.droid)

**Supported versions:** `Cirrus Uncinus 3.1.12`

| Patch | Details |
|---|---|
| **Disable Play license check** | Removes the PairIP 'Get this app from Play' startup dialog by disabling the whole LicenseClient remediation chain. |
| **Harvest PairIP strings (pass-1)** | Runs the PairIP VM untouched and reflectively dumps every orphan string holder's value to logcat (tag PAIRIP_STRINGS) — no holder class is modified. Dev utility — disable after harvesting. |
| **Harvest: debuggable manifest (pass-1)** | Sets android:debuggable=true. Dev utility — NOT used by the current reflective harvest (the VM traps on debuggable); kept for future diagnostics. |
| **Harvest: packaging-only no-op (pass-1)** | Touches nothing — exercises only the CLI repackage/sign path. Dev diagnostic: if the VM still crashes with ONLY this enabled, the trigger is packaging, not patch content. |
| **Strip PairIP protection** | Skips the PairIP native startup VM program and restores real app initialisation by shipping the VM-encrypted lifecycle classes and redirecting the reflective lifecycle stubs. Required for the app to start on 3.1.8+. |
| **Unlock Premium** | Unlocks all meteoblue Weather premium features by making the billing repository always report an active purchase. |

---

## Pocket Casts (au.com.shiftyjelly.pocketcasts)

**Supported versions:** `8.26.4`

| Patch | Details |
|---|---|
| **Unlock Patron** | Unlocks Pocket Casts Patron yearly feature checks. |
| **Unlock Patron (Wear OS)** | Unlocks Pocket Casts Patron yearly feature checks for Wear OS. |

---

## theScore (com.fivemobile.thescore)

**Supported versions:** `26.17.0` `26.16.1` `26.15.0` `26.12.0`

| Patch | Details |
|---|---|
| **Hide Leagues tab sections** | Adds options in Morphe Settings to hide the league chips and the Spotlight section on the Leagues tab. |
| **Hide Scorecast blocks** | Adds options in Morphe Settings to hide blocks on a game's Scorecast tab, such as Game News and Odds. |
| **Hide bottom navigation tabs** | Adds options in Morphe Settings to hide the News, Scores, Favorites and Bet tabs. Leagues is always shown. |
| **Hide game and league tabs** | Adds options in Morphe Settings to hide individual top tabs on game and league screens. |
| **Keep classic game screen** | Adds an option in Morphe Settings (on by default) to keep the classic game screen if theScore turns on its redesigned one, so the game tab and Scorecast patches keep working. |
| **Remove ads** | Removes ads everywhere: the startup splash, banners and large ads on every screen, sponsor ads, full-screen ads and video ads. |

---

## Today Weather (mobi.lockdown.weather)

**Supported versions:** `2.5.0-6`

| Patch | Details |
|---|---|
| **Unlock Premium** | Unlocks all premium features. |

---

## WarnWetter (de.dwd.warnapp)

**Supported versions:** `5.4.2` `5.5.1`

| Patch | Details |
|---|---|
| **Unlock full version** | Unlocks the WarnWetter 'Vollversion' (extra products, widgets and quadrant push warnings) by making the full-version gate always report unlocked. |

---

## Windy (com.windyty.android)

**Supported versions:** `51.0.1`

| Patch | Details |
|---|---|
| **Unlock Premium** | Unlocks Windy Pro features by patching the versioned JS bundle. Sets subscription store default to 'premium' (P1), forces gr=true (P2) and hasAny()=true (P3) at module load. Prevents cu() from clearing the subscription store (P4) and flips its body class call from remove to add (P5), ensuring the 'subs-premium' CSS class persists on &lt;body&gt; even when the server reports no active subscription. Unlocks higher tile zoom, 1-hour forecast steps, premium minifest API params, the premium calendar view, and all premium UI. |

---

## Universal

| Patch | Details |
|---|---|
| **Disable PairIP license check** | Disables PairIP license verification, VM checks, and repeated background checks. |
| **Fix Firebase after re-signing** | Fixes Firebase services (push notifications, Remote Config, Firebase Auth) that break after Morphe re-signs the app with a different certificate. Apply with Original app certificate patch — no other config needed. |
| **GmsCore support (MicroG)** | Routes Google Play Services calls through MicroG instead of real GPS. Works for: Google apps (YouTube, Maps, News, Photos) and third-party apps using classic Google Sign-In (Android 13 and below). Does not work for: Android 14+ Credential Manager sign-in (most modern third-party apps), Play Integrity / SafetyNet checks, or apps with custom auth. Requires MicroG RE installed. Apply with Original app certificate patch.<br><sub>Options: MicroG package name, Main activity class (optional), Custom package name (optional)</sub> |
| **Provide Original app certificate** | Automatically reads the signing certificate from the APK you are patching — no original app installed or file provided needed. Only fill the options below if you are patching an APK that was already re-signed (e.g. a previously patched build): in that case point to the original APK file, or enter the certificate manually.<br><sub>Options: Path to original APK (if uninstalled), Certificate SHA-1 (manual), Certificate SHA-256 (manual), +1 more</sub> |
| **Spoof Widevine / DRM level** | Reports Widevine L1 (hardware DRM) to apps that check DRM level locally. Useful for apps that refuse to play HD/4K content on L3 devices or after re-signing. Does not bypass server-side DRM - Netflix, Disney+ and similar are not affected.<br><sub>Options: Widevine security level to report, HDCP level to report</sub> |
| **Spoof app signature** | Makes the app think its signing certificate is unchanged after Morphe re-signs it. Useful when an app crashes or shows a tamper warning because it checks its own certificate. Does not bypass Play Integrity / SafetyNet hardware attestation. Apply with Original app certificate patch.<br><sub>Options: Package name override (optional)</sub> |
| **Spoof install source** | Makes the app think it was installed from a specific store (default: Google Play). Useful when an app blocks features or shows errors because it detects it was not installed from the Play Store. Only affects what the app itself sees - does not change the real system install record.<br><sub>Options: Store to impersonate</sub> |
