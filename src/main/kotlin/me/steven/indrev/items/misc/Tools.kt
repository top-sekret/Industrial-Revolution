package me.steven.indrev.items.misc

import net.minecraft.world.item.Item
import net.minecraft.world.item.ToolMaterial

// 26.3: ShovelItem/HoeItem/AxeItem/... are gone; tools are plain Items configured
// through Item.Properties builders (which attach the TOOL component).

class IRBasicSword(material: ToolMaterial, attackDamage: Int, attackSpeed: Float, settings: Item.Properties) : Item(settings.sword(material, attackDamage.toFloat(), attackSpeed))
class IRBasicShovel(material: ToolMaterial, attackDamage: Float, attackSpeed: Float, settings: Item.Properties) : Item(settings.shovel(material, attackDamage, attackSpeed))
class IRBasicPickaxe(material: ToolMaterial, attackDamage: Int, attackSpeed: Float, settings: Item.Properties) : Item(settings.pickaxe(material, attackDamage.toFloat(), attackSpeed))
class IRBasicHoe(material: ToolMaterial, attackDamage: Int, attackSpeed: Float, settings: Item.Properties) : Item(settings.hoe(material, attackDamage.toFloat(), attackSpeed))
class IRBasicAxe(material: ToolMaterial, attackDamage: Float, attackSpeed: Float, settings: Item.Properties) : Item(settings.axe(material, attackDamage, attackSpeed))