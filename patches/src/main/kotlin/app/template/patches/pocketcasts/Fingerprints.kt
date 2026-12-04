package app.template.patches.pocketcasts

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.fieldAccess
import com.android.tools.smali.dexlib2.AccessFlags

// Verified against Pocket Casts 8.26.1 (versionCode 9473).

private const val SUBSCRIPTION_TIER = "Lau/com/shiftyjelly/pocketcasts/payment/SubscriptionTier;"

// Membership.<obfuscated method>()<obfuscated UserType enum> — the analytics
// "user type" computed from the account's Subscription (Paid/Free/Unsigned).
// The method name ("a"), its return type, and that return type's own class
// name all change every build. What's stable is that the method body directly
// compares the current SubscriptionTier against the real, non-obfuscated
// `SubscriptionTier.Plus` and `SubscriptionTier.Patron` constants -- so those
// two field reads, in the order they appear in the method body, anchor the
// match instead of any obfuscated name.
val MembershipStatusFingerprint = Fingerprint(
    definingClass = "Lau/com/shiftyjelly/pocketcasts/models/type/Membership;",
    parameters = emptyList(),
    filters = listOf(
        fieldAccess(definingClass = SUBSCRIPTION_TIER, name = "Plus", type = SUBSCRIPTION_TIER),
        fieldAccess(definingClass = SUBSCRIPTION_TIER, name = "Patron", type = SUBSCRIPTION_TIER),
    ),
)

// Locates whichever enum constant class currently represents the "Paid"
// membership status, by the one thing about it that never changes: its
// Kotlin enum constant name, passed as a string literal to
// Enum.<init>(String, int) in its own generated constructor. The holder
// enum's class name and this constant's field name on that holder are both
// obfuscated and unstable (see UnlockPlusPatch.kt for how the holder type
// and ordinal are resolved dynamically from this fingerprint at patch time).
val PaidMembershipTierConstructorFingerprint = Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    name = "<init>",
    returnType = "V",
    parameters = emptyList(),
    strings = listOf("Paid"),
)

// Membership.<obfuscated method>(<obfuscated param>)Z — checks whether a
// specific feature is included in the account's membership. Deliberately
// does not match on the parameter type (an internal, obfuscated feature
// enum): the single-object-param boolean methods on this class are the
// feature check AND the generated `equals(Ljava/lang/Object;)Z`, and since
// equals overrides Object it is never obfuscated — excluding it by name is
// stable across builds and leaves the feature check as the unique match.
// Keyed off `settings.cachedMembership`, so with an honest server mapper
// (see UnlockPlusPatch.kt) this is the only thing that keeps banner/discover
// ads disabled for free accounts.
val MembershipHasFeatureFingerprint = Fingerprint(
    definingClass = "Lau/com/shiftyjelly/pocketcasts/models/type/Membership;",
    returnType = "Z",
    parameters = listOf("L"),
    custom = { method, _ -> method.name != "equals" },
)

// Locates the obfuscated `SignInState.SignedIn` data class. Its dex type name
// is renamed every build, but the Kotlin compiler bakes the original class name
// into the generated toString(): `SignedIn(email=..., subscription=...)` — a
// string no other class in the app contains. The match lands on that toString
// method; `originalClassDef` then yields the class itself, whose no-arg
// boolean getters (isSignedInAsFree / isSignedInAsPlus / isSignedInAsPatron /
// isExpiredTrial, plus an always-true isSignedIn) are identified structurally
// at patch time in UnlockPlusPatch.kt. This class is THE gate the whole UI
// keys on (folders, themes, cloud files, transcripts, upgrade banners, …).
val SignInStateSignedInFingerprint = Fingerprint(
    strings = listOf("SignedIn(email="),
)
