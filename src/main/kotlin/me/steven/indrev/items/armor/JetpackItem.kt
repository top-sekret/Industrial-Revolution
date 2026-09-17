package me.steven.indrev.items.armor

import me.steven.indrev.IndustrialRevolutionClient
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.armor.IRArmorMaterial
import me.steven.indrev.registry.IRFluidRegistry
import me.steven.indrev.utils.*
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.Item
import net.minecraft.world.item.equipment.ArmorType
import net.minecraft.world.item.ItemStack
import net.minecraft.network.chat.Component
import net.minecraft.ChatFormatting
import kotlin.math.roundToInt

class JetpackItem(id: String, tier: Tier) : Item(itemSettings(id).stacksTo(1).humanoidArmor(IRArmorMaterial.JETPACK.material, ArmorType.CHESTPLATE)), JetpackHandler {

    init {
        FluidStorage.ITEM.registerForItems({ _, ctx -> JetpackHandler.JetpackFluidStorage(this, ctx) }, this)
    }

    override val capacity = bucket * (10L * (tier.ordinal + 1))

    override val fluidFilter: (FluidVariant) -> Boolean = { it.isOf(IRFluidRegistry.HYDROGEN_STILL) }

    override fun appendHoverText(
        stack: ItemStack,
        context: Item.TooltipContext,
        display: net.minecraft.world.item.component.TooltipDisplay,
        tooltip: java.util.function.Consumer<Component>,
        flag: TooltipFlag
    ) {
        val fuel = getFuelStored(stack)
        if (fuel.amount > 0) {
            getTooltip(fuel.resource, fuel.amount, capacity).forEach { tooltip.accept(it) }
            tooltip.accept(EMPTY)
        }
        tooltip.accept(
            translatable("item.indrev.jetpack.tooltip", literal("").append(
                IndustrialRevolutionClient.JETPACK_TOGGLE_KEYBINDING.translatedKeyMessage).withStyle(ChatFormatting.AQUA)).withStyle(
                ChatFormatting.GRAY))
    }

    override fun getBarWidth(stack: ItemStack): Int {
        val volume = getFuelStored(stack)
        return (13.0 - (((capacity - volume.amount()) * 13) / capacity).toDouble()).roundToInt()
    }

    override fun getBarColor(stack: ItemStack): Int = (getFuelStored(stack).resource.fluid as? me.steven.indrev.fluids.BaseFluid)?.color ?: 0xFFFFFFFF.toInt()

    override fun isBarVisible(stack: ItemStack): Boolean = getFuelStored(stack).amount > 0
}
