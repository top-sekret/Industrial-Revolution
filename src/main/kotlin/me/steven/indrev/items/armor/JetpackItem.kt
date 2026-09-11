package me.steven.indrev.items.armor

import me.steven.indrev.IndustrialRevolutionClient
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.armor.IRArmorMaterial
import me.steven.indrev.registry.IRFluidRegistry
import me.steven.indrev.utils.*
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.item.ArmorItem
import net.minecraft.world.item.ItemStack
import net.minecraft.network.chat.Component
import net.minecraft.ChatFormatting
import net.minecraft.world.level.Level
import kotlin.math.roundToInt

class JetpackItem(tier: Tier) : ArmorItem(IRArmorMaterial.JETPACK, Type.CHESTPLATE, itemSettings().stacksTo(1)), JetpackHandler {

    init {
        FluidStorage.ITEM.registerForItems({ _, ctx -> JetpackHandler.JetpackFluidStorage(this, ctx) }, this)
    }

    override val capacity = bucket * (10L * (tier.ordinal + 1))

    override val fluidFilter: (FluidVariant) -> Boolean = { it.isOf(IRFluidRegistry.HYDROGEN_STILL) }

    override fun appendHoverText(
        stack: ItemStack,
        world: Level?,
        tooltip: MutableList<Component>,
        context: TooltipFlag?
    ) {
        val fuel = getFuelStored(stack)
        if (fuel.amount > 0) {
            tooltip.addAll(getTooltip(fuel.resource, fuel.amount, capacity))
            tooltip.add(EMPTY)
        }
        tooltip.add(
            translatable("item.indrev.jetpack.tooltip", literal("").append(
                IndustrialRevolutionClient.JETPACK_TOGGLE_KEYBINDING.translatedKeyMessage).withStyle(ChatFormatting.AQUA)).withStyle(
                ChatFormatting.GRAY))
        super.appendHoverText(stack, world, tooltip, context)
    }

    override fun getBarWidth(stack: ItemStack): Int {
        val volume = getFuelStored(stack)
        return (13.0 - (((capacity - volume.amount()) * 13) / capacity).toDouble()).roundToInt()
    }

    override fun getBarColor(stack: ItemStack): Int = FluidRenderHandlerRegistry.INSTANCE.get(getFuelStored(stack).resource.fluid).getFluidColor(null, null, getFuelStored(stack).resource.fluid.defaultFluidState())

    override fun isBarVisible(stack: ItemStack): Boolean = getFuelStored(stack).amount > 0

}