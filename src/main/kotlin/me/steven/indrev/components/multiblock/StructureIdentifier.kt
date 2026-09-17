package me.steven.indrev.components.multiblock

import net.minecraft.resources.Identifier

class StructureIdentifier(val modId: String, val structure: String, val variant: String) {
    val identifier: Identifier = Identifier.fromNamespaceAndPath(modId, "$structure/$variant")

    override fun equals(other: Any?): Boolean = other is StructureIdentifier && other.identifier == identifier
    override fun hashCode(): Int = identifier.hashCode()
}
