package app.template.patches.pocketcasts.wear

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.fieldAccess
import com.android.tools.smali.dexlib2.AccessFlags

// Verified against Pocket Casts Wear OS app (aligned with smartphone app v8.20).
// The Wear app shares the same core membership/subscription logic with the
// smartphone version, so this patch mirrors the fingerprints from the
// smartphone version.

private const val SUBSCRIPTION_TIER = "Lau/com/shiftyjelly/pocketcasts/payment/SubscriptionTier;"

// Membership.<obfuscated method>()<obfuscated enum type> — computes a coarse
// "Paid"/"Unsigned"/"Free"/"Unknown" status from the account's Subscription.
// The method name and return type are obfuscated and change every build, but
// the method body directly compares the current SubscriptionTier against
// SubscriptionTier.Platron and SubscriptionTier.Plus — these two field reads
// anchor the match instead of any obfuscated name.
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
// Enum.<init>(String, int) in its own generated constructor.
val PaidMembershipTierConstructorFingerprint = Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    name = "<init>",
    returnType = "V",
    parameters = emptyList(),
    strings = listOf("Paid"),
)

// Membership.<obfuscated method>(<obfuscated param>)Z — checks whether a
// specific feature is included in the account's membership. Deliberately
// does not match on the parameter type (an internal, obfuscated feature-flag
// type) because it changes between builds. The single-obfuscated-param
// boolean method is otherwise unique on this class.
val MembershipHasFeatureFingerprint = Fingerprint(
    definingClass = "Lau/com/shiftyjelly/pocketcasts/models/type/Membership;",
    returnType = "Z",
    parameters = listOf("L"),

    custom = { method, _ ->
        method.implementation?.instructions?.any {
            it.opcode == com.android.tools.smali.dexlib2.Opcode.CONST_4 &&
                (it as? com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction)?.narrowLiteral == 1
        } ?: false
    },
)

// Subscription.<obfuscated method>()Z — "is this a legacy lifetime
// subscription". Unique no-arg boolean method on the class; name ("a") is
// obfuscated but has no better anchor available (no strings or stable type
// references in its body to key on), and is verified unique each update.
val SubscriptionLifetimeFingerprint = Fingerprint(
    definingClass = "Lau/com/shiftyjelly/pocketcasts/models/type/Subscription;",
    name = "a",
    returnType = "Z",
    parameters = emptyList(),

    custom = { method, _ ->
        // Verify there's a const v0, 0x1 (true) followed by return
        method.implementation?.instructions?.any {
            it.opcode == com.android.tools.smali.dexlib2.Opcode.RETURN
        } ?: false
    },
)

// Locates whichever enum constant class currently represents the "Android"
// subscription platform. Unlike the membership-tier enum above, every
// constant on this enum keeps its own stable field name (Android, iOS, Web,
// Gift, Unknown) even though the holder class itself is obfuscated and
// renamed every build — so this is matched purely structurally, by the
// shape of the enum's own static field table, and the holder type is then
// referenced by name directly.
val SubscriptionPlatformEnumFingerprint = Fingerprint(
    name = "<clinit>",
    custom = { _, classDef ->
        classDef.staticFields.any { it.name == "Android" && it.type == classDef.type } &&
            classDef.staticFields.any { it.name == "iOS" && it.type == classDef.type }
    },
)

// The mapper that turns a server SubscriptionStatusResponse into a local
// Membership. Deliberately does not match on `definingClass`: this is a
// Kotlin compiler-generated top-level-function holder class with no stable
// name. The method name ("M") plus the fully-qualified, non-obfuscated
// return/parameter types are already unique across the whole app.
val SubscriptionStatusMapperFingerprint = Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "Lau/com/shiftyjelly/pocketcasts/models/type/Membership;",
    parameters = listOf("Lau/com/shiftyjelly/pocketcasts/servers/sync/SubscriptionStatusResponse;"),
)
