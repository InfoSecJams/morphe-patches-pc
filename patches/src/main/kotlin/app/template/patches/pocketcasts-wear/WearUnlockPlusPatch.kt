package app.template.patches.pocketcasts.wear

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.shared.Constants.POCKET_CASTS_WEAR_COMPATIBILITY
import app.template.patches.shared.clearBody

// Verified against Pocket Casts Wear OS 8.26.1w (versionCode 109473).
// Feature gating on the Wear app goes through Membership.hasFeature() and the
// SubscriptionStatusResponse -> Membership mapper; the old status enum was
// removed in 8.26w, so unlike the smartphone patch there is no status method
// to force.
//
// IMPORTANT: unlike the smartphone app, the Wear app is NOT desugared (min
// API 26) and contains no Lj$/time/* classes — java.time types must be
// referenced as Ljava/time/..., and the 7-param Subscription constructor
// (Tier, Cycle, platform, Instant, Z, I, Z) needs invoke-direct/range
// {v1 .. v8} (this + 7 args = 8 register slots). Using the smartphone
// patch's Lj$/time/Instant or a short range causes a VerifyError at class
// load and the app force-closes on launch.
@Suppress("unused")
val wearUnlockPlusPatch = bytecodePatch(
    name = "Unlock Patron (Wear OS)",
    description = "Unlocks Pocket Casts Patron yearly feature checks for Wear OS.",
    default = true,
) {
    compatibleWith(POCKET_CASTS_WEAR_COMPATIBILITY)

    execute {
        val platformType = resolveAndroidPlatformType()

        // Membership.<obfuscated method>(<obfuscated param>)Z — checks if a feature
        // is included in the account's membership
        MembershipHasFeatureFingerprint.method.apply {
            clearBody()
            addInstructions(
                0,
                """
                    const/4 v0, 0x1
                    return v0
                """.trimIndent(),
            )
        }

        // Subscription.<obfuscated method>()Z — "is this a legacy lifetime subscription"
        // No-arg boolean method, verified unique
        SubscriptionLifetimeFingerprint.method.apply {
            clearBody()
            addInstructions(
                0,
                """
                    const/4 v0, 0x1
                    return v0
                """.trimIndent(),
            )
        }

        // SubscriptionStatusMapper — converts server SubscriptionStatusResponse to local Membership
        SubscriptionStatusMapperFingerprint.method.apply {
            clearBody()
            addInstructions(
                0,
                """
                    new-instance v0, Lau/com/shiftyjelly/pocketcasts/models/type/Membership;
                    new-instance v1, Lau/com/shiftyjelly/pocketcasts/models/type/Subscription;
                    sget-object v2, Lau/com/shiftyjelly/pocketcasts/payment/SubscriptionTier;->Patron:Lau/com/shiftyjelly/pocketcasts/payment/SubscriptionTier;
                    sget-object v3, Lau/com/shiftyjelly/pocketcasts/payment/BillingCycle;->Yearly:Lau/com/shiftyjelly/pocketcasts/payment/BillingCycle;
                    sget-object v4, $platformType->Android:$platformType
                    const-wide v5, 0x3bb2cc5c000L
                    invoke-static {v5, v6}, Ljava/time/Instant;->ofEpochMilli(J)Ljava/time/Instant;
                    move-result-object v5
                    const/4 v6, 0x1
                    const/16 v7, 0x270f
                    const/4 v8, 0x1
                    invoke-direct/range {v1 .. v8}, Lau/com/shiftyjelly/pocketcasts/models/type/Subscription;-><init>(Lau/com/shiftyjelly/pocketcasts/payment/SubscriptionTier;Lau/com/shiftyjelly/pocketcasts/payment/BillingCycle;${platformType}Ljava/time/Instant;ZIZ)V
                    new-instance v2, Ljava/util/ArrayList;
                    invoke-direct {v2}, Ljava/util/ArrayList;-><init>()V
                    invoke-direct {v0, v1, v5, v2}, Lau/com/shiftyjelly/pocketcasts/models/type/Membership;-><init>(Lau/com/shiftyjelly/pocketcasts/models/type/Subscription;Ljava/time/Instant;Ljava/util/List;)V
                    return-object v0
                """.trimIndent(),
            )
        }
    }
}

/**
 * Resolves the enum class that currently holds the "Android" subscription
 * platform constant (obfuscated, renamed every build). Every constant on this
 * enum keeps a stable field name (Android, iOS, Web, Gift, Unknown), so we
 * reference it directly by type.
 */
private fun app.morphe.patcher.patch.BytecodePatchContext.resolveAndroidPlatformType(): String {
    val classDef = SubscriptionPlatformEnumFingerprint.originalClassDef
        ?: throw PatchException("Subscription platform enum class definition not found.")
    return classDef.type
}
