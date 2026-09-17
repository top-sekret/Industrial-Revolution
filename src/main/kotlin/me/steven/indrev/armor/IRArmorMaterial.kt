package me.steven.indrev.armor

import me.steven.indrev.utils.identifier
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.sounds.SoundEvents
import net.minecraft.tags.TagKey
import net.minecraft.world.item.equipment.ArmorMaterial
import net.minecraft.world.item.equipment.ArmorType
import net.minecraft.world.item.equipment.EquipmentAssets
import net.minecraft.resources.ResourceKey

enum class IRArmorMaterial(val material: ArmorMaterial) {

    MODULAR(
        armorMaterial(0, intArrayOf(1, 3, 2, 1), 1.0F, 1.0F, null, "modular")
    ),
    STEEL_ELYTRA(
        armorMaterial(30, intArrayOf(1, 1, 1, 1), 1.0F, 0F, "repairs_steel_armor", "steel_elytra")
    ),
    JETPACK(
        armorMaterial(30, intArrayOf(1, 1, 1, 1), 1.0F, 0F, null, "jetpack")
    ),
    STEEL(
        armorMaterial(30, intArrayOf(2, 6, 7, 2), 1.0F, 0F, "repairs_steel_armor", "steel")
    ),
    COPPER(
        armorMaterial(14, intArrayOf(2, 4, 5, 2), 0.0F, 0.0F, "repairs_copper_armor", "copper")
    ),
    TIN(
        armorMaterial(10, intArrayOf(1, 4, 5, 2), 0.0F, 0.0F, "repairs_tin_armor", "tin")
    ),
    BRONZE(
        armorMaterial(15, intArrayOf(2, 5, 6, 2), 0.0F, 0.0F, "repairs_bronze_armor", "bronze")
    ),
    LEAD(
        armorMaterial(20, intArrayOf(2, 4, 4, 1), 0.0F, 0.0F, "repairs_lead_armor", "lead")
    ),
    SILVER(
        armorMaterial(30, intArrayOf(1, 4, 4, 1), 0.0F, 0.0F, "repairs_silver_armor", "silver")
    );
}

private fun armorMaterial(
    durability: Int,
    armorValues: IntArray,
    toughness: Float,
    knockbackResistance: Float,
    repairTag: String?,
    assetName: String
): ArmorMaterial {
    val defense = mapOf(
        ArmorType.HELMET to armorValues[0],
        ArmorType.CHESTPLATE to armorValues[1],
        ArmorType.LEGGINGS to armorValues[2],
        ArmorType.BOOTS to armorValues[3]
    )
    return ArmorMaterial(
        durability,
        defense,
        15,
        SoundEvents.ARMOR_EQUIP_IRON,
        toughness,
        knockbackResistance,
        // materials without a repair item point at an intentionally empty tag
        TagKey.create(Registries.ITEM, identifier(repairTag ?: "empty")),
        ResourceKey.create(EquipmentAssets.ROOT_ID, identifier(assetName))
    )
}
