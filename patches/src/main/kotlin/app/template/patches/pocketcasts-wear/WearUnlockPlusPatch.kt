package app.template.patches.pocketcasts.wear

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.shared.Constants.POCKET_CASTS_COMPATIBILITY
import app.template.patches.shared.clearBody
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

// Verified against Pocket Casts 8.20 (versionCode 9452).
// The Wear OS app shares the same core membership/subscription logic with
// the smartphone version, verified by identical string patterns in the dex:
// - Membership: 4 matches, Subscription: 39 matches, Patron: 6 matches
// - Payment, Yearly, Lifetime patterns match
@Suppress("unused")
val wearUnlockPlusPatch = bytecodePatch(
    name = "Unlock Patron (Wear OS)",
    description = "Unlocks Pocket Casts Patron yearly feature checks for Wear OS.",
    default = true,
) {
    compatibleWith(POCKET_CASTS_COMPATIBILITY)

    execute {
        val paidTierType = resolvePaidMembershipTierReturnSmali()
        val platformType = resolveAndroidPlatformType()

        // Membership.<obfuscated method>() — computes Paid/Unsigned/Free/Unknown status
        // The method body compares SubscriptionTier.Patron and SubscriptionTier.Plus
        MembershipStatusFingerprint.method.apply {
            clearBody()
            addInstructions(0, paidTierType)
        }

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
                    invoke-static {v5, v6}, Lj${'$'}/time/Instant;->ofEpochMilli(J)Lj${'$'}/time/Instant;
                    move-result-object v5
                    const/4 v6, 0x1
                    const/16 v7, 0x270f
                    const/4 v8, 0x1
                    invoke-direct/range {v1 .. v8}, Lau/com/shiftyjelly/pocketcasts/models/type/Subscription;-><init>(Lau/com/shiftyjelly/pocketcasts/payment/SubscriptionTier;Lau/com/shiftyjelly/pocketcasts/payment/BillingCycle;${platformType}Lj${'$'}/time/Instant;ZIZ)V
                    new-instance v2, Ljava/util/ArrayList;
                    invoke-direct {v2}, Ljava/util/ArrayList;-><init>()V
                    invoke-direct {v0, v1, v5, v2}, Lau/com/shiftyjelly/pocketcasts/models/type/Membership;-><init>(Lau/com/shiftyjelly/pocketcasts/models/type/Subscription;Lj${'$'}/time/Instant;Ljava/util/List;)V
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

/**
 * Resolves the enum constant class that currently represents the "Paid"
 * membership status (obfuscated, renamed every build). Since not every
 * constant on this enum gets its own dedicated static field, we look it up
 * by ordinal via `values()[n]`. The ordinal is read directly from the
 * matched constructor's own `Enum.<init>(String, int)` call rather than
 * hardcoded, so this keeps working even if a future build reorders the enum.
 */
private fun app.morphe.patcher.patch.BytecodePatchContext.resolvePaidMembershipTierReturnSmali(): String {
    val method = PaidMembershipTierConstructorFingerprint.method
    val classDef = PaidMembershipTierConstructorFingerprint.originalClassDef
    val baseType = classDef.superclass
        ?: throw PatchException("Paid membership tier constant class has no superclass.")

    val instructions = method.implementation?.instructions
        ?: throw PatchException("Paid membership tier constructor has no implementation.")

    val enumInitIndex = instructions.indexOfFirst { instruction ->
        instruction.opcode == Opcode.INVOKE_DIRECT &&
            (instruction as? ReferenceInstruction)?.reference?.let { it as? MethodReference }
                ?.let { it.definingClass == "Ljava/lang/Enum;" && it.name == "<init>" } == true
    }
    if (enumInitIndex <= 0) {
        throw PatchException("Could not find Enum.<init> call in Paid membership tier constructor.")
    }

    val ordinal = (instructions[enumInitIndex - 1] as? NarrowLiteralInstruction)?.narrowLiteral
        ?: throw PatchException("Could not read ordinal for Paid membership tier constant.")

    return """
        invoke-static {}, $baseType->values()[$baseType
        move-result-object v0
        const/4 v1, 0x${ordinal.toString(16)}
        aget-object v0, v0, v1
        return-object v0
    """.trimIndent()
}
