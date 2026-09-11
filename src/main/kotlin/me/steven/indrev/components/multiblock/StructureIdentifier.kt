package me.steven.indrev.components.multiblock

import net.minecraft.resources.ResourceLocation

class StructureIdentifier(val modId: String, val structure: String, val variant: String): ResourceLocation(modId, "$structure/$variant")