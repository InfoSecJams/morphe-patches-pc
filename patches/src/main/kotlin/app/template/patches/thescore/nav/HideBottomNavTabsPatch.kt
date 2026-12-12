package app.template.patches.thescore.nav

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.newInstance
import app.morphe.patcher.patch.bytecodePatch
import app.template.patches.thescore.settings.settingsPatch
import app.template.patches.thescore.shared.Constants.COMPATIBILITY_THESCORE
import app.template.patches.thescore.shared.Constants.EXTENSION_PACKAGE
import app.template.patches.thescore.shared.addInstructionsAtControlFlowLabel
import app.template.patches.thescore.shared.callBeforeReturnVoid
import app.template.patches.thescore.shared.filterReturnedInts
import app.template.patches.thescore.shared.setExtensionIsPatchIncluded

private const val EXTENSION_CLASS = "$EXTENSION_PACKAGE/patches/BottomNavPatch;"

/**
 * BottomNavController(navGraphIds, …, tabs, …): exactly two List parameters, the last of which
 * is the tab list. 26.17.0 added a trailing non-List parameter after the tabs, so the position
 * is not fixed. After checking that navGraphIds and tabs line up, it creates a SparseArray of
 * fragment tags.
 */
internal object BottomNavControllerConstructorFingerprint : Fingerprint(
    name = "<init>",
    strings = listOf("bottomNavigation#"),
    filters = listOf(newInstance("Landroid/util/SparseArray;")),
    custom = { method, _ ->
        method.parameterTypes.count { it.toString() == "Ljava/util/List;" } == 2
    }
)

/**
 * SettingsStorageGateway: the saved "last active" bottom tab, or Scores if none.
 */
internal object SavedBottomTabFingerprint : Fingerprint(
    returnType = "I",
    parameters = listOf(),
    strings = listOf("navigator.last_active_tab_v2"),
)

@Suppress("unused")
val hideBottomNavTabsPatch = bytecodePatch(
    name = "Hide bottom navigation tabs",
    description = "Adds options in Morphe Settings to hide the News, Scores, Favorites and Bet tabs. Leagues is always shown.",
    default = true
) {
    compatibleWith(COMPATIBILITY_THESCORE)

    dependsOn(settingsPatch)

    execute {
        setExtensionIsPatchIncluded(EXTENSION_CLASS)

        BottomNavControllerConstructorFingerprint.let {
            it.method.apply {
                // The tab list is the last of the two List parameters (p0 is "this").
                val tabsParamIndex = parameterTypes.indexOfLast { type -> type.toString() == "Ljava/util/List;" }
                val tabsRegister = "p${tabsParamIndex + 1}"

                // Filter only the visible tabs, after the app checked they match the nav graphs.
                addInstructionsAtControlFlowLabel(
                    it.instructionMatches.first().index,
                    """
                        invoke-static/range { $tabsRegister .. $tabsRegister }, $EXTENSION_CLASS->filterTabs(Ljava/util/List;)Ljava/util/List;
                        move-result-object $tabsRegister
                    """
                )

                // Back returns to the "home" tab (News); use Leagues if News is hidden.
                callBeforeReturnVoid("$EXTENSION_CLASS->fixHomeTab(Ljava/lang/Object;)V")
            }
        }

        // Start on Leagues if the tab the app would open on is hidden.
        SavedBottomTabFingerprint.method.filterReturnedInts("$EXTENSION_CLASS->getStartTab(I)I")
    }
}
