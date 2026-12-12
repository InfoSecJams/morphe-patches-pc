package app.template.patches.thescore.scorecast

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.thescore.settings.settingsPatch
import app.template.patches.thescore.shared.Constants.COMPATIBILITY_THESCORE
import app.template.patches.thescore.shared.Constants.EXTENSION_PACKAGE
import app.template.patches.thescore.shared.filterReturnedObjects
import app.template.patches.thescore.shared.referencesType
import app.template.patches.thescore.shared.setExtensionIsPatchIncluded
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.iface.ClassDef

private const val EXTENSION_CLASS = "$EXTENSION_PACKAGE/patches/ScorecastPatch;"

/**
 * The Scorecast (matchup) page is built from per-sport strategy classes (MatchupPageStrategy.kt
 * up to 26.16.1, structurally identical since). They form a sealed hierarchy rooted at an
 * abstract class whose <init> seeds the default ordered block lists from the block-type enum;
 * every strategy has getters returning such a list of block types, and the page builder adds
 * one block per entry. Filtering those lists removes whole blocks.
 */
@Suppress("unused")
val hideScorecastBlocksPatch = bytecodePatch(
    name = "Hide Scorecast blocks",
    description = "Adds options in Morphe Settings to hide blocks on a game's Scorecast tab, such as Game News and Odds.",
    default = true
) {
    compatibleWith(COMPATIBILITY_THESCORE)

    dependsOn(settingsPatch)

    execute {
        setExtensionIsPatchIncluded(EXTENSION_CLASS)

        // The block-type enum: the only enum carrying the GAME_NEWS constant name.
        val blockEnum = getAllClassesWithString("GAME_NEWS")
            .singleOrNull { classDef -> classDef.superclass == "Ljava/lang/Enum;" }
            ?: throw PatchException("Scorecast block enum not found")

        // The strategy hierarchy root: abstract, whose only non-constructor methods are
        // no-arg block-list getters, and which seeds them from the block enum.
        val root = buildList {
            classDefForEach { classDef ->
                val blockGetters = classDef.methods.filter { method ->
                    method.name != "<init>" &&
                        method.parameterTypes.isEmpty() &&
                        method.returnType == "Ljava/util/List;"
                }
                if (AccessFlags.ABSTRACT.isSet(classDef.accessFlags) &&
                    !AccessFlags.INTERFACE.isSet(classDef.accessFlags) &&
                    blockGetters.size >= 3 &&
                    blockGetters.size == classDef.methods.count() - 1 &&
                    classDef.methods.any { it.implementation != null && it.referencesType(blockEnum.type) }
                ) add(classDef)
            }
        }.singleOrNull() ?: throw PatchException("Scorecast strategy root class not found")

        // The strategies are the root plus every class extending it, transitively.
        val classDefsByType = buildMap {
            classDefForEach { put(it.type, it) }
        }
        fun extendsRoot(classDef: ClassDef): Boolean {
            var current = classDef
            while (true) {
                val superclass = current.superclass
                if (superclass == null || superclass == "Ljava/lang/Object;") return false
                if (superclass == root.type) return true
                current = classDefsByType[superclass] ?: return false
            }
        }

        val strategyClasses = buildList { classDefForEach { if (it.type == root.type || extendsRoot(it)) add(it) } }

        var hooked = 0
        strategyClasses.forEach { classDef ->
            val getters = classDef.methods.filter { method ->
                method.returnType == "Ljava/util/List;" &&
                    method.parameterTypes.isEmpty() &&
                    method.implementation != null
            }
            if (getters.isEmpty()) return@forEach

            mutableClassDefBy(classDef).methods
                .filter { mutable -> getters.any { it.name == mutable.name && it.parameterTypes.isEmpty() } }
                .forEach { getter ->
                    getter.filterReturnedObjects(
                        "$EXTENSION_CLASS->filterBlocks(Ljava/util/List;)Ljava/util/List;"
                    )
                    hooked++
                }
        }

        if (hooked == 0) throw PatchException("No Scorecast strategy getters found under ${root.type}")
    }
}
