package me.steven.indrev.tools

import me.steven.indrev.registry.IRItemRegistry
import net.minecraft.world.item.Tier
import net.minecraft.world.item.crafting.Ingredient

enum class IRToolMaterial(
    private val miningLevel: Int,
    private val itemDurability: Int,
    private val miningSpeed: Float,
    private val attackDamage: Float,
    private val enchantability: Int,
    private val repairIngredient: () -> Ingredient?
) : Tier {
    TIN(1, 200, 4.0f, 1.0f, 14, { Ingredient.of(IRItemRegistry.TIN_INGOT()) }),
    COPPER(2, 300, 4.5f, 1.0f, 14, { Ingredient.of(IRItemRegistry.COPPER_INGOT()) }),
    STEEL(3, 600, 4.5f, 2.0f, 14, { Ingredient.of(IRItemRegistry.STEEL_INGOT()) }),
    LEAD(2, 900, 3.0f, 2.0f, 8, { Ingredient.of(IRItemRegistry.LEAD_INGOT()) }),
    BRONZE(2, 500, 3.5f, 2.5f, 12, { Ingredient.of(IRItemRegistry.BRONZE_INGOT()) }),
    SILVER(2, 500, 5.0f, 1.0f, 24, { Ingredient.of(IRItemRegistry.SILVER_INGOT()) });

    override fun getAttackDamageBonus(): Float = attackDamage
    override fun getUses(): Int = itemDurability
    override fun getEnchantmentValue(): Int = enchantability
    override fun getLevel(): Int = miningLevel
    override fun getSpeed(): Float = miningSpeed
    override fun getRepairIngredient(): Ingredient? = repairIngredient()
}
