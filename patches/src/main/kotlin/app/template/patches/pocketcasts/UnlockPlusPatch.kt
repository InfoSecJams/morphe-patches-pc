package app.template.patches.pocketcasts

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.template.patches.shared.Constants.POCKET_CASTS_COMPATIBILITY
import app.template.patches.shared.clearBody
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

// Verified against Pocket Casts 8.26.1 (versionCode 9473). See Fingerprints.kt
// for the reasoning behind each match strategy and which identifiers are
// obfuscated.
//
// ## Architecture note — do NOT fake the server mapper.
// An earlier revision of this patch also replaced
// `SubscriptionStatusResponse.toMembership()` with a hardcoded Patron
// Membership. That unlocks the UI, but it poisons the sync path: during every
// "Refresh now" the data sync runs `DataSyncProcess.syncCloudFiles()`, which
// calls `SubscriptionManager.fetchFreshSubscription()`. That goes through the
// SAME mapper, so a free account appeared subscribed and the app then hit the
// Plus-only cloud files API, which the server rejects; the resulting
// HttpException failed the entire data sync and the refresh ended in
// RefreshState.Failed ("refresh now does nothing"). The unlock must therefore
// live DOWNSTREAM of the mapper — force the `SignInState.SignedIn` tier
// getters — while the mapper stays honest so `fetchFreshSubscription()`
// returns null for free accounts and the sync skips cloud files entirely.
// (The upstream guard `if (subscription != null) userEpisodeManager.syncFiles()`
// is exactly what keeps stock free accounts syncing cleanly.)
@Suppress("unused")
val unlockPlusPatch = bytecodePatch(
    name = "Unlock Patron",
    description = "Unlocks Pocket Casts Patron yearly feature checks.",
    default = true,
) {
    compatibleWith(POCKET_CASTS_COMPATIBILITY)

    execute {
        val paidTierType = resolvePaidMembershipTierReturnSmali()

        MembershipStatusFingerprint.method.apply {
            clearBody()
            addInstructions(0, paidTierType)
        }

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

        patchSignInStateTierGetters()
    }
}

/**
 * Forces the `SignInState.SignedIn` tier getters that the whole UI keys on:
 *
 * - `isSignedInAsFree` → false (also makes the inlined `isNoAccountOrFree`
 *   false, hiding upgrade banners and keeping folder-grouped podcast lists)
 * - `isSignedInAsPlus` → true
 * - `isSignedInAsPatron` → true (together these make the interface default
 *   `isSignedInAsPlusOrPatron` true: folders, Patron themes, cloud files,
 *   transcripts, watch access, …)
 *
 * `isSignedIn` already compiles to `const true` and `isExpiredTrial` stays
 * honest (false without a Gift subscription), so neither is touched. The
 * `Subscription` parameter of the data class stays whatever the honest server
 * mapper produced (null for free accounts), keeping the sync path intact.
 */
private fun BytecodePatchContext.patchSignInStateTierGetters() {
    val signedInClass = SignInStateSignedInFingerprint.originalClassDef
    val subscriptionType = "Lau/com/shiftyjelly/pocketcasts/models/type/Subscription;"
    val tierType = "Lau/com/shiftyjelly/pocketcasts/payment/SubscriptionTier;"

    fun Method.staticFieldReads(): List<FieldReference> =
        implementation?.instructions
            ?.filter { it.opcode == Opcode.SGET_OBJECT && it is ReferenceInstruction }
            ?.map { (it as ReferenceInstruction).reference as FieldReference }
            ?: emptyList()

    fun Method.instanceFieldReads(): List<FieldReference> =
        implementation?.instructions
            ?.filter { it.opcode == Opcode.IGET_OBJECT && it is ReferenceInstruction }
            ?.map { (it as ReferenceInstruction).reference as FieldReference }
            ?: emptyList()

    fun Method.invokesAnything(): Boolean =
        implementation?.instructions?.any { it is ReferenceInstruction && it.reference is MethodReference } == true

    val methods = mutableClassDefBy(signedInClass.type).methods

    // isSignedInAsFree(): the only no-arg boolean whose body merely reads the
    // class's Subscription-typed field and null-checks it — no enum reads, no
    // calls. (isExpiredTrial reads the Gift platform enum and calls
    // Instant.now/compareTo; isSignedIn reads nothing at all.)
    val isSignedInAsFree = methods.singleOrNull { method ->
        method.returnType == "Z" && method.parameterTypes.isEmpty() &&
            method.instanceFieldReads().any { it.type == subscriptionType } &&
            method.staticFieldReads().isEmpty() &&
            !method.invokesAnything()
    } ?: throw PatchException(
        "Could not locate SignInState.SignedIn.isSignedInAsFree() in ${signedInClass.type}.",
    )

    // isSignedInAsPlus(): the only no-arg boolean reading SubscriptionTier.Plus.
    val isSignedInAsPlus = methods.singleOrNull { method ->
        method.returnType == "Z" && method.parameterTypes.isEmpty() &&
            method.staticFieldReads().any { it.definingClass == tierType && it.name == "Plus" }
    } ?: throw PatchException(
        "Could not locate SignInState.SignedIn.isSignedInAsPlus() in ${signedInClass.type}.",
    )

    // isSignedInAsPatron(): the only no-arg boolean reading SubscriptionTier.Patron.
    val isSignedInAsPatron = methods.singleOrNull { method ->
        method.returnType == "Z" && method.parameterTypes.isEmpty() &&
            method.staticFieldReads().any { it.definingClass == tierType && it.name == "Patron" }
    } ?: throw PatchException(
        "Could not locate SignInState.SignedIn.isSignedInAsPatron() in ${signedInClass.type}.",
    )

    // All three methods keep their original register count; each replacement
    // only reuses an existing register (v0 is either a free local or p0 being
    // reassigned to the boolean return value immediately before returning —
    // the same shape as the stock always-true isSignedIn()).
    isSignedInAsFree.patchToReturn(
        """
            const/4 v0, 0x0
            return v0
        """.trimIndent(),
    )
    isSignedInAsPlus.patchToReturn(
        """
            const/4 v0, 0x1
            return v0
        """.trimIndent(),
    )
    isSignedInAsPatron.patchToReturn(
        """
            const/4 v0, 0x1
            return v0
        """.trimIndent(),
    )
}

private fun MutableMethod.patchToReturn(instructions: String) = apply {
    clearBody()
    addInstructions(0, instructions)
}

/**
 * Resolves the enum constant class that currently represents the "Paid"
 * membership status (obfuscated, renamed every build -- see
 * [PaidMembershipTierConstructorFingerprint]) and builds the smali needed to
 * return its singleton instance. Since not every constant on this enum gets
 * its own dedicated static field (only the ones directly referenced by
 * field elsewhere in the app do), the constant is looked up by ordinal via
 * `values()[n]` instead -- the ordinal is read directly from the matched
 * constructor's own `Enum.<init>(String, int)` call rather than hardcoded,
 * so this keeps working even if a future build reorders the enum.
 */
private fun BytecodePatchContext.resolvePaidMembershipTierReturnSmali(): String {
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

    val ordinal = (instructions[enumInitIndex - 1] as? com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction)?.narrowLiteral
        ?: throw PatchException("Could not read ordinal for Paid membership tier constant.")

    return """
        invoke-static {}, $baseType->values()[$baseType
        move-result-object v0
        const/4 v1, 0x${ordinal.toString(16)}
        aget-object v0, v0, v1
        return-object v0
    """.trimIndent()
}
