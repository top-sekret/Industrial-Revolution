package me.steven.indrev.items.misc

import net.minecraft.world.item.*

//fuck Mojang with protected shit

class IRBasicSword(material: ToolMaterial, attackDamage: Int, attackSpeed: Float, settings: Properties) : Item(settings.sword(material, attackDamage.toFloat(), attackSpeed))
class IRBasicShovel(material: ToolMaterial, attackDamage: Float, attackSpeed: Float, settings: Properties) : ShovelItem(material, attackDamage, attackSpeed, settings)
class IRBasicPickaxe(material: ToolMaterial, attackDamage: Int, attackSpeed: Float, settings: Properties) : Item(settings.pickaxe(material, attackDamage.toFloat(), attackSpeed))
class IRBasicHoe(material: ToolMaterial, attackDamage: Int, attackSpeed: Float, settings: Properties) : HoeItem(material, attackDamage.toFloat(), attackSpeed, settings)
class IRBasicAxe(material: ToolMaterial, attackDamage: Float, attackSpeed: Float, settings: Properties) : AxeItem(material, attackDamage, attackSpeed, settings)
