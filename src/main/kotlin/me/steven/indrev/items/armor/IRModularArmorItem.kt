package me.steven.indrev.items.armor

import com.google.common.collect.ImmutableMultimap
import com.google.common.collect.Multimap
import dev.emi.stepheightentityattribute.StepHeightEntityAttributeMain
import me.steven.indrev.IndustrialRevolutionClient
import me.steven.indrev.api.AttributeModifierProvider
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.armor.IRArmorMaterial
import me.steven.indrev.gui.tooltip.modular.ModularTooltipData
import me.steven.indrev.items.energy.IREnergyItem
import me.steven.indrev.registry.IRFluidRegistry
import me.steven.indrev.tools.modular.ArmorModule
import me.steven.indrev.tools.modular.IRModularItem
import me.steven.indrev.utils.*
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry
import net.fabricmc.fabric.api.entity.event.v1.FabricElytraItem
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.client.gui.screens.Screen
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.inventory.tooltip.TooltipComponent
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.ArmorItem
import net.minecraft.world.item.DyeableArmorItem
import net.minecraft.world.item.ItemStack
import net.minecraft.network.chat.Component
import net.minecraft.ChatFormatting
import net.minecraft.world.level.Level
import team.reborn.energy.api.EnergyStorage
import team.reborn.energy.impl.SimpleItemEnergyStorageImpl
import java.util.*
import kotlin.math.roundToInt

class IRModularArmorItem(type: ArmorItem.Type, maxStored: Long, settings: Properties) :
    DyeableArmorItem(IRArmorMaterial.MODULAR, type, settings), IRModularItem<ArmorModule>, AttributeModifierProvider, IREnergyItem, JetpackHandler, FabricElytraItem {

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

    fun getFluidItemBarColor(stack: ItemStack): Int = FluidRenderHandlerRegistry.INSTANCE.get(getFuelStored(stack).resource.fluid).getFluidColor(null, null, null)

    fun isFluidItemBarVisible(stack: ItemStack): Boolean = getFuelStored(stack).amount > 0

    override fun getBarColor(stack: ItemStack?): Int = getDurabilityBarColor(stack)

    override fun isBarVisible(stack: ItemStack?): Boolean = hasDurabilityBar(stack)

    override fun getBarWidth(stack: ItemStack?): Int = getDurabilityBarProgress(stack)

    override fun isEnchantable(stack: ItemStack?): Boolean = false

    override fun appendHoverText(stack: ItemStack, world: Level?, tooltip: MutableList<Component>?, context: TooltipFlag?) {
        if (Screen.hasShiftDown()) {
            getInstalledTooltip(getInstalled(stack), stack, tooltip)
        }
        val fuel = getFuelStored(stack)
        if (fuel.amount > 0) {
            tooltip?.add(EMPTY)
            tooltip?.addAll(getTooltip(fuel.resource, fuel.amount, capacity))
            tooltip?.add(EMPTY)
        }
        tooltip?.add(
            translatable("item.indrev.modular_item.tooltip", literal("").append(
                IndustrialRevolutionClient.MODULAR_CONTROLLER_KEYBINDING.translatedKeyMessage).withStyle(ChatFormatting.AQUA)).withStyle(
                ChatFormatting.GRAY))
        if (ArmorModule.JETPACK.isInstalled(stack))
            tooltip?.add(
                translatable("item.indrev.jetpack.tooltip", literal("").append(
                    IndustrialRevolutionClient.JETPACK_TOGGLE_KEYBINDING.translatedKeyMessage).withStyle(ChatFormatting.AQUA)).withStyle(
                    ChatFormatting.GRAY))
    }

    override fun isValidRepairItem(stack: ItemStack?, ingredient: ItemStack?): Boolean = false

    override fun getColor(stack: ItemStack?): Int {
        val nbt = stack!!.getTagElement("display")
        return if (nbt != null && nbt.contains("color", 99)) nbt.getInt("color") else -1
    }

    fun getMaxShield(protectionLevel: Int) = protectionLevel * 100.0

    override fun getCompatibleModules(itemStack: ItemStack): Array<ArmorModule> {
        val armor = itemStack.item as? ArmorItem ?: return emptyArray()
        return when (armor.equipmentSlot) {
            EquipmentSlot.HEAD -> ArmorModule.COMPATIBLE_HELMET
            EquipmentSlot.CHEST -> ArmorModule.COMPATIBLE_CHEST
            EquipmentSlot.LEGS -> ArmorModule.COMPATIBLE_LEGS
            EquipmentSlot.FEET -> ArmorModule.COMPATIBLE_BOOTS
            else -> return emptyArray()
        }
    }

    override fun getInstalled(stack: ItemStack): List<ArmorModule> {
        val tag = stack.tag ?: return emptyList()
        return getCompatibleModules(stack).filter { module -> module != ArmorModule.COLOR }.mapNotNull { module ->
            if (tag.contains(module.key)) module
            else null
        }
    }

    override fun useCustomElytra(entity: LivingEntity, chestStack: ItemStack, tickElytra: Boolean): Boolean {
        if (ReinforcedElytraItem.canFallFly(chestStack)) {
            if (tickElytra) {
                doVanillaElytraTick(entity, chestStack)
            }
            return true
        }

        return false
    }

    override fun getAttributeModifiers(
        itemStack: ItemStack,
        equipmentSlot: EquipmentSlot
    ): Multimap<Attribute, AttributeModifier> {
        val item = itemStack.item as IRModularArmorItem
        val itemIo = energyOf(itemStack)
        if (itemIo == null || itemIo.amount <= 0) {
            return ImmutableMultimap.of()
        } else if (equipmentSlot == item.equipmentSlot) {
            val level = ArmorModule.PROTECTION.getLevel(itemStack).toDouble()
            val uUID = MODIFIERS[equipmentSlot.index]
            val attr = ImmutableMultimap.builder<Attribute, AttributeModifier>()
            if (level > 0) {
                val toughnessModifier = AttributeModifier(uUID, "Armor toughness", item.toughness * level, AttributeModifier.Operation.ADDITION)
                attr.put(
                    Attributes.ARMOR_TOUGHNESS,
                    toughnessModifier
                )
                val armorModifier = AttributeModifier(uUID, "Armor modifier", item.defense * level, AttributeModifier.Operation.ADDITION)
                attr.put(
                    Attributes.ARMOR,
                    armorModifier
                )
            }
            val speedLevel = ArmorModule.SPEED.getLevel(itemStack) * 0.9
            if (speedLevel > 0) {
                attr.put(
                    Attributes.MOVEMENT_SPEED,
                    AttributeModifier(SPEED_MODIFIER, "Speed", speedLevel, AttributeModifier.Operation.MULTIPLY_TOTAL)
                )

                attr.put(
                    StepHeightEntityAttributeMain.STEP_HEIGHT,
                    AttributeModifier(STEP_HEIGHT_MODIFIER, "Step-Height", 1.0, AttributeModifier.Operation.ADDITION)
                )
            }
            return attr.build()
        }
        return getDefaultAttributeModifiers(equipmentSlot)
    }

    override fun getTooltipImage(stack: ItemStack): Optional<TooltipComponent> {
        val handler = energyOf(stack) ?: return Optional.empty()
        val modules = getInstalled(stack)
        return Optional.of(ModularTooltipData(handler.amount, handler.capacity, modules) { it.getLevel(stack) })
    }

    companion object {
        private val MODIFIERS = arrayOf(
            UUID.fromString("845DB27C-C624-495F-8C9F-6020A9A58B6B"),
            UUID.fromString("D8499B04-0E66-4726-AB29-64469D734E0D"),
            UUID.fromString("9F3D476D-C118-4544-8365-64846904B48E"),
            UUID.fromString("2AD3F246-FEE1-4E67-B886-69FD380BB150")
        )
        private val SPEED_MODIFIER = UUID.randomUUID()
        private val STEP_HEIGHT_MODIFIER = UUID.randomUUID()
    }
}