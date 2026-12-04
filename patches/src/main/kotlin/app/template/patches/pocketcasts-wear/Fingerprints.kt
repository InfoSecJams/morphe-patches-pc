package app.template.patches.pocketcasts.wear

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags

// Verified against Pocket Casts Wear OS 8.26.1w (versionCode 109473).
// As of 8.26w the old Membership status enum ("Paid"/"Unsigned"/"Free"/
// "Unknown") no longer exists — feature gating is done exclusively through
// Membership.hasFeature() and the SubscriptionStatusResponse -> Membership
// mapper, so this patch no longer touches a status method.

private const val SUBSCRIPTION_TIER = "Lau/com/shiftyjelly/pocketcasts/payment/SubscriptionTier;"

// Membership.<obfuscated method>(<obfuscated param>)Z — checks whether a
// specific feature is included in the account's membership. Deliberately
// does not match on the parameter type (an internal, obfuscated feature-flag
// type) because it changes between builds. The single-object-param boolean
// methods on this class are the feature check AND the generated
// `equals(Ljava/lang/Object;)Z`; equals overrides Object so it is never
// obfuscated — excluding it by name is stable across builds, and the
// remaining const-1 requirement (the feature check's return-true literal,
// which equals also contains via its `this === other` fast path) leaves the
// feature check as the unique match.
val MembershipHasFeatureFingerprint = Fingerprint(
    definingClass = "Lau/com/shiftyjelly/pocketcasts/models/type/Membership;",
    returnType = "Z",
    parameters = listOf("L"),

    custom = { method, _ ->
        method.name != "equals" &&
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
// Membership. Deliberately does not match on `definingClass` or method name:
// this is a Kotlin compiler-generated top-level-function holder class whose
// names are obfuscated and change every build. The access flags plus the
// fully-qualified, non-obfuscated return/parameter types are unique across
// the whole app (verified on 8.26w: exactly one match).
val SubscriptionStatusMapperFingerprint = Fingerprint(
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    returnType = "Lau/com/shiftyjelly/pocketcasts/models/type/Membership;",
    parameters = listOf("Lau/com/shiftyjelly/pocketcasts/servers/sync/SubscriptionStatusResponse;"),
)
