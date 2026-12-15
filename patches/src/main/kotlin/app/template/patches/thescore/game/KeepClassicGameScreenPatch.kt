package app.template.patches.thescore.game

import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.template.patches.thescore.settings.settingsPatch
import app.template.patches.thescore.shared.Constants.COMPATIBILITY_THESCORE
import app.template.patches.thescore.shared.Constants.EXTENSION_PACKAGE
import app.template.patches.thescore.shared.addInstructionsAtControlFlowLabel
import app.template.patches.thescore.shared.setExtensionIsPatchIncluded
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference

private const val EXTENSION_CLASS = "$EXTENSION_PACKAGE/patches/GameScreenPatch;"

/**
 * Remote flag that switches the game screen to the redesigned layout.
 */
private const val NEW_GAME_SCREEN_FLAG = "com.thescore.new_matchup_page"

/** A read of the remote flag: the move-result instruction that receives the flag value. */
private data class FlagRead(val method: MutableMethod, val moveResultIndex: Int)

@Suppress("unused")
val keepClassicGameScreenPatch = bytecodePatch(
    name = "Keep classic game screen",
    description = "Adds an option in Morphe Settings (on by default) to keep the classic game screen if theScore " +
        "turns on its redesigned one, so the game tab and Scorecast patches keep working.",
    default = true
) {
    compatibleWith(COMPATIBILITY_THESCORE)

    dependsOn(settingsPatch)

    execute {
        setExtensionIsPatchIncluded(EXTENSION_CLASS)

        // The flag is read in several places, and their number varies between versions:
        // 26.16.1 has one reader (the navigation gate), 26.17.0 added two more (view model
        // config builders), so fingerprinting a single method is not enough — unhooked readers
        // still route to the redesigned game screen, where the game tab and Scorecast settings
        // have no effect. Instead, hook every read. Each one is the idiom
        //     const-string "com.thescore.new_matchup_page"
        //     invoke-… { … }, L…;->x(Ljava/lang/String;)Z   (the remote flag lookup)
        //     move-result vN
        // which the remote config defaults registry (a bare const-string, no call) does not match.
        // The lookup is an interface method up to 26.16.1 and a virtual method since, so the
        // invoke opcode is not restricted.
        val flagReads = mutableListOf<FlagRead>()

        getAllClassesWithString(NEW_GAME_SCREEN_FLAG).forEach { classDef ->
            mutableClassDefBy(classDef).methods.forEach { method ->
                val instructions = method.implementation?.instructions?.toList() ?: return@forEach

                instructions.forEachIndexed { index, instruction ->
                    val string = (instruction as? ReferenceInstruction)?.reference as? StringReference
                    if (string?.string != NEW_GAME_SCREEN_FLAG) return@forEachIndexed

                    val callReference = (instructions.getOrNull(index + 1) as? ReferenceInstruction)
                        ?.reference as? MethodReference
                    if (callReference == null ||
                        callReference.parameterTypes.toList() != listOf("Ljava/lang/String;") ||
                        callReference.returnType != "Z"
                    ) return@forEachIndexed

                    val moveResult = instructions.getOrNull(index + 2) as? OneRegisterInstruction
                    if (moveResult?.opcode != Opcode.MOVE_RESULT) return@forEachIndexed

                    flagReads += FlagRead(method, index + 2)
                }
            }
        }

        if (flagReads.isEmpty()) {
            throw PatchException("No read of the remote flag \"$NEW_GAME_SCREEN_FLAG\" was found")
        }

        flagReads
            .groupBy({ it.method }, { it.moveResultIndex })
            .forEach { (method, moveResultIndexes) ->
                method.apply {
                    // Highest index first, so the insertions do not shift the remaining ones.
                    moveResultIndexes.sortedDescending().forEach { moveResultIndex ->
                        val register = getInstruction<OneRegisterInstruction>(moveResultIndex).registerA

                        addInstructionsAtControlFlowLabel(
                            moveResultIndex + 1,
                            """
                                invoke-static/range { v$register .. v$register }, $EXTENSION_CLASS->useNewGameScreen(Z)Z
                                move-result v$register
                            """
                        )
                    }
                }
            }
    }
}
