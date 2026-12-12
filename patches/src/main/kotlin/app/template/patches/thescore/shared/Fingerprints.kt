package app.template.patches.thescore.shared

import app.morphe.patcher.anyInstruction
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.resource.ResourceType
import app.morphe.patcher.resourceLiteral
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.ClassDef

/**
 * Matches a use of a resource id. theScore's feature modules read ids from their (unobfuscated)
 * library R classes, e.g. `sget Lcom/thescore/repositories/R$string;->title_help:I`, instead of
 * inlining the constant. Both forms are accepted in case a future build inlines them.
 */
internal fun resourceReference(type: ResourceType, name: String) = anyInstruction(
    fieldAccess(
        definingClass = "/R\$${type.value};",
        name = name,
        type = "I",
        opcode = Opcode.SGET,
    ),
    resourceLiteral(type, name),
)

/**
 * theScore is obfuscated with R8. Up to 26.16.1 classes kept their Kotlin SourceFile attribute
 * (e.g. "MastheadAdManagerDelegate.kt"), but since 26.17.0 every class carries only a generic
 * r8-map-id, so fingerprints match structurally (strings, shapes, class hierarchies) instead.
 * [isFrom] still matches when the attribute is present, i.e. on the older app versions.
 */
internal fun ClassDef.isFrom(sourceFileName: String) = sourceFile == sourceFileName
