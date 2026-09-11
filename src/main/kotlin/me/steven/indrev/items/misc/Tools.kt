package me.steven.indrev.items.misc

import net.minecraft.world.item.*

//fuck Mojang with protected shit

class IRBasicSword(material: Tier, attackDamage: Int, attackSpeed: Float, settings: Properties) : SwordItem(material, attackDamage, attackSpeed, settings)
class IRBasicShovel(material: Tier, attackDamage: Float, attackSpeed: Float, settings: Properties) : ShovelItem(material, attackDamage, attackSpeed, settings)
class IRBasicPickaxe(material: Tier, attackDamage: Int, attackSpeed: Float, settings: Properties) : PickaxeItem(material, attackDamage, attackSpeed, settings)
class IRBasicHoe(material: Tier, attackDamage: Int, attackSpeed: Float, settings: Properties) : HoeItem(material, attackDamage, attackSpeed, settings)
class IRBasicAxe(material: Tier, attackDamage: Float, attackSpeed: Float, settings: Properties) : AxeItem(material, attackDamage, attackSpeed, settings)