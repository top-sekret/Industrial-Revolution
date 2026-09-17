package me.steven.indrev.tools.modular

import me.steven.indrev.registry.IRItemRegistry
import net.minecraft.client.Minecraft
import net.minecraft.world.item.Items
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.level.ItemLike
import net.minecraft.world.item.ItemStack
import me.steven.indrev.utils.literal
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting

enum class ArmorModule(
    override val key: String,
    val slots: Array<EquipmentSlot>,
    override val maxLevel: Int,
    override val item: ItemLike,
    val hasTexture: Boolean,
    val hasOverlay: Boolean,
) : Module {
    NIGHT_VISION("night_vision", arrayOf(EquipmentSlot.HEAD), 1, { IRItemRegistry.NIGHT_VISION_MODULE_ITEM }, true, true),
    SPEED("speed", arrayOf(EquipmentSlot.LEGS), 3, { IRItemRegistry.SPEED_MODULE_ITEM }, false, false),
    JUMP_BOOST("jump_boost", arrayOf(EquipmentSlot.FEET), 3, { IRItemRegistry.JUMP_BOOST_MODULE_ITEM },false, false),
    BREATHING("breathing", arrayOf(EquipmentSlot.HEAD), 1, { IRItemRegistry.BREATHING_MODULE_ITEM }, false, false),
    FEATHER_FALLING("feather_falling", arrayOf(EquipmentSlot.FEET), 1, { IRItemRegistry.FEATHER_FALLING_MODULE_ITEM }, false, false),
    PROTECTION("protection", arrayOf(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET), 3, { IRItemRegistry.PROTECTION_MODULE_ITEM }, true, true),
    AUTO_FEEDER("auto_feeder", arrayOf(EquipmentSlot.HEAD), 1, { IRItemRegistry.AUTO_FEEDER_MODULE_ITEM }, false, false),
    CHARGER("charger", arrayOf(EquipmentSlot.CHEST), 1, { IRItemRegistry.CHARGER_MODULE_ITEM }, false, false),
    SOLAR_PANEL("solar_panel", arrayOf(EquipmentSlot.HEAD), 2, { IRItemRegistry.SOLAR_PANEL_MODULE_ITEM }, false, false),
    FIRE_RESISTANCE("fire_resistance", arrayOf(EquipmentSlot.CHEST),1, { IRItemRegistry.FIRE_RESISTANCE_MODULE_ITEM }, false, false),
    PIGLIN_TRICKER("piglin_tricker", arrayOf(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET), 1, { IRItemRegistry.PIGLIN_TRICKER_MODULE_ITEM },false, false),
    ELYTRA("elytra", arrayOf(EquipmentSlot.CHEST), 1, { IRItemRegistry.ELYTRA_MODULE_ITEM }, false, false),
    MAGNET("magnet", arrayOf(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET), 1, { IRItemRegistry.MAGNET_MODULE }, false, false),
    JETPACK("jetpack", arrayOf(EquipmentSlot.CHEST), 1, { IRItemRegistry.JETPACK_MODULE_ITEM }, false, false),
    WATER_AFFINITY("water_affinity", arrayOf(EquipmentSlot.CHEST, EquipmentSlot.LEGS), 1, { IRItemRegistry.WATER_AFFINITY_MODULE }, false, false) {
        override fun getTooltip(stack: ItemStack, tooltip: MutableList<Component>?) {
            val chestplate = translatable("item.indrev.module_water_affinity.on", translatable("item.indrev.module_water_affinity.chestplate").withStyle(ChatFormatting.GOLD))
            tooltip?.add(chestplate.withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC))
            tooltip?.add(literal("   ")
                .append(translatable("item.indrev.module_water_affinity.tooltip")
                    .withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC)))
            val legs = translatable("item.indrev.module_water_affinity.on", translatable("item.indrev.module_water_affinity.leggings").withStyle(ChatFormatting.GOLD))
            tooltip?.add(legs.withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC))
            tooltip?.add(literal("   ")
                .append(translatable("item.indrev.module_water_affinity.tooltip1")
                    .withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC)))
            tooltip?.add(literal(" "))
            if (Minecraft.getInstance().hasShiftDown()) {
                val maxLevelText = translatable(
                    "item.indrev.module_max_level",
                    literal(maxLevel.toString()).withStyle(ChatFormatting.GOLD)
                )
                tooltip?.add(maxLevelText.withStyle(ChatFormatting.BLUE))
            }

            tooltip?.add(translatable("item.indrev.module_parts").withStyle(ChatFormatting.BLUE))
            slots.forEach {
                tooltip?.add(translatable("item.indrev.module_parts_${it.toString().lowercase()}").withStyle(ChatFormatting.GOLD))
            }
        }
                                                                                                                                                  },
    COLOR("color", arrayOf(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET), -1, { Items.AIR },false, false);

    override fun getTooltip(stack: ItemStack, tooltip: MutableList<Component>?) {
        super.getTooltip(stack, tooltip)
        tooltip?.add(translatable("item.indrev.module_parts").withStyle(ChatFormatting.BLUE))
        slots.forEach {
            tooltip?.add(translatable("item.indrev.module_parts_${it.toString().lowercase()}").withStyle(ChatFormatting.GOLD))
        }
    }

    companion object {
        val COMPATIBLE: Array<ArmorModule> = values()
        val COMPATIBLE_HELMET: Array<ArmorModule> = COMPATIBLE.filter { it.slots.contains(EquipmentSlot.HEAD) }.toTypedArray()
        val COMPATIBLE_CHEST: Array<ArmorModule> = COMPATIBLE.filter { it.slots.contains(EquipmentSlot.CHEST) }.toTypedArray()
        val COMPATIBLE_LEGS: Array<ArmorModule> = COMPATIBLE.filter { it.slots.contains(EquipmentSlot.LEGS) }.toTypedArray()
        val COMPATIBLE_BOOTS: Array<ArmorModule> = COMPATIBLE.filter { it.slots.contains(EquipmentSlot.FEET) }.toTypedArray()
    }
}