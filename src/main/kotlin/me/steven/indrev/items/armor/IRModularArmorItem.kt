package me.steven.indrev.items.armor

import me.steven.indrev.IndustrialRevolutionClient
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.armor.IRArmorMaterial
import me.steven.indrev.gui.tooltip.modular.ModularTooltipData
import me.steven.indrev.items.energy.IREnergyItem
import me.steven.indrev.registry.IRFluidRegistry
import me.steven.indrev.tools.modular.ArmorModule
import me.steven.indrev.tools.modular.IRModularItem
import me.steven.indrev.tools.modular.Module
import me.steven.indrev.utils.*
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.client.Minecraft
import net.minecraft.core.component.DataComponents
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.EquipmentSlotGroup
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.Item
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.ItemAttributeModifiers
import net.minecraft.world.inventory.tooltip.TooltipComponent
import net.minecraft.world.item.ItemStack
import net.minecraft.network.chat.Component
import net.minecraft.ChatFormatting
import team.reborn.energy.api.EnergyStorage
import team.reborn.energy.impl.SimpleItemEnergyStorageImpl
import java.util.*
import kotlin.math.roundToInt

class IRModularArmorItem(val armorType: net.minecraft.world.item.equipment.ArmorType, maxStored: Long, settings: Properties) :
    Item(settings.humanoidArmor(IRArmorMaterial.MODULAR.material, armorType)), IRModularItem<ArmorModule>, IREnergyItem, JetpackHandler {

    val equipmentSlot: EquipmentSlot = armorType.slot

    init {
        EnergyStorage.ITEM.registerForItems({ _, ctx -> SimpleItemEnergyStorageImpl.createSimpleStorage(ctx, maxStored, Tier.MK4.io, Tier.MK4.io) }, this)
    }

    override val fluidFilter: (FluidVariant) -> Boolean = { it.isOf(IRFluidRegistry.HYDROGEN_STILL) }

    override val capacity: Long = bucket * 10

    override fun isUsable(stack: ItemStack): Boolean = ArmorModule.JETPACK.getLevel(stack) > 0

    fun getFluidItemBarStep(stack: ItemStack): Int {
        val volume = getFuelStored(stack)
        return (13.0 - (((capacity - volume.amount()) * 13) / capacity)).roundToInt()
    }

    fun getFluidItemBarColor(stack: ItemStack): Int = (getFuelStored(stack).resource.fluid as? me.steven.indrev.fluids.BaseFluid)?.color ?: 0xFFFFFFFF.toInt()

    fun isFluidItemBarVisible(stack: ItemStack): Boolean = getFuelStored(stack).amount > 0

    override fun isBarVisible(stack: ItemStack): Boolean = stack.isDamaged

    override fun getBarWidth(stack: ItemStack): Int {
        val remaining = stack.maxDamage - stack.damageValue
        return (remaining * 13 / stack.maxDamage).coerceAtMost(13)
    }

    override fun getBarColor(stack: ItemStack): Int {
        val remaining = stack.maxDamage - stack.damageValue
        return (remaining * 14 / stack.maxDamage).coerceIn(0, 13)
    }

    override fun appendHoverText(
        stack: ItemStack,
        context: Item.TooltipContext,
        display: net.minecraft.world.item.component.TooltipDisplay,
        tooltip: java.util.function.Consumer<Component>,
        flag: TooltipFlag
    ) {
        if (Minecraft.getInstance().hasShiftDown()) {
            val moduleTooltip = mutableListOf<Component>()
            getInstalledTooltip(getInstalled(stack), stack, moduleTooltip)
            moduleTooltip.forEach { tooltip.accept(it) }
        }
        val fuel = getFuelStored(stack)
        if (fuel.amount > 0) {
            tooltip.accept(EMPTY)
            getTooltip(fuel.resource, fuel.amount, capacity).forEach { tooltip.accept(it) }
            tooltip.accept(EMPTY)
        }
        tooltip.accept(
            translatable("item.indrev.modular_item.tooltip", literal("").append(
                IndustrialRevolutionClient.MODULAR_CONTROLLER_KEYBINDING.translatedKeyMessage).withStyle(ChatFormatting.AQUA)).withStyle(
                ChatFormatting.GRAY))
        if (ArmorModule.JETPACK.isInstalled(stack))
            tooltip.accept(
                translatable("item.indrev.jetpack.tooltip", literal("").append(
                    IndustrialRevolutionClient.JETPACK_TOGGLE_KEYBINDING.translatedKeyMessage).withStyle(ChatFormatting.AQUA)).withStyle(
                    ChatFormatting.GRAY))
    }

    fun getColor(stack: ItemStack?): Int {
        return stack?.components?.getOrDefault(me.steven.indrev.components.IRDataComponents.ARMOR_COLOR, -1) ?: -1
    }

    fun setColor(stack: ItemStack, color: Int) {
        stack.set(me.steven.indrev.components.IRDataComponents.ARMOR_COLOR, color)
    }

    fun getMaxShield(protectionLevel: Int) = protectionLevel * 100.0

    override fun getCompatibleModules(itemStack: ItemStack): Array<ArmorModule> {
        return when (equipmentSlot) {
            EquipmentSlot.HEAD -> ArmorModule.COMPATIBLE_HELMET
            EquipmentSlot.CHEST -> ArmorModule.COMPATIBLE_CHEST
            EquipmentSlot.LEGS -> ArmorModule.COMPATIBLE_LEGS
            EquipmentSlot.FEET -> ArmorModule.COMPATIBLE_BOOTS
            else -> emptyArray()
        }
    }

    override fun getInstalled(stack: ItemStack): List<ArmorModule> {
        val tag = Module.selectedModules(stack)
        return getCompatibleModules(stack).filter { module -> module != ArmorModule.COLOR }.mapNotNull { module ->
            if (tag.contains(module.key)) module
            else null
        }
    }

    /**
     * Rebuilds the stack's attribute modifiers from the base armor values plus the
     * installed module bonuses. Called whenever modules are applied to the item.
     */
    fun updateAttributeModifiers(stack: ItemStack) {
        val base = stack.components.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
        val builder = ItemAttributeModifiers.builder()
        base.modifiers().forEach { entry ->
            builder.add(entry.attribute(), entry.modifier(), entry.slot())
        }

        val slotGroup = EquipmentSlotGroup.bySlot(equipmentSlot)
        val level = ArmorModule.PROTECTION.getLevel(stack).toDouble()
        if (level > 0) {
            val material = IRArmorMaterial.MODULAR.material
            builder.add(
                Attributes.ARMOR_TOUGHNESS,
                AttributeModifier(MODIFIERS[equipmentSlot.index], material.toughness() * level, AttributeModifier.Operation.ADD_VALUE),
                slotGroup
            )
            builder.add(
                Attributes.ARMOR,
                AttributeModifier(MODIFIERS[equipmentSlot.index], (material.defense()[armorType] ?: 0).toDouble(), AttributeModifier.Operation.ADD_VALUE),
                slotGroup
            )
        }
        val speedLevel = ArmorModule.SPEED.getLevel(stack) * 0.9
        if (speedLevel > 0) {
            builder.add(
                Attributes.MOVEMENT_SPEED,
                AttributeModifier(SPEED_MODIFIER, speedLevel, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                slotGroup
            )
        }

        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.build())
    }

    override fun getTooltipImage(stack: ItemStack): Optional<TooltipComponent> {
        val handler = energyOf(stack) ?: return Optional.empty()
        val modules = getInstalled(stack)
        return Optional.of(ModularTooltipData(handler.amount, handler.capacity, modules) { it.getLevel(stack) })
    }

    companion object {
        private val MODIFIERS = arrayOf(
            identifier("modular_armor/helmet"),
            identifier("modular_armor/chestplate"),
            identifier("modular_armor/leggings"),
            identifier("modular_armor/boots")
        )
        private val SPEED_MODIFIER = identifier("modular_armor/speed")
    }
}
