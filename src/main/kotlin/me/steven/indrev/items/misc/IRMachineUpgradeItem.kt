package me.steven.indrev.items.misc

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blocks.machine.FacingMachineBlock
import me.steven.indrev.blocks.machine.HorizontalFacingMachineBlock
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.registry.IRItemRegistry
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.world.InteractionResult
import net.minecraft.ChatFormatting
import net.minecraft.world.level.Level
import java.util.*

class IRMachineUpgradeItem(settings: Properties, val from: Tier, val to: Tier) : Item(settings) {
    override fun appendHoverText(stack: ItemStack, context: Item.TooltipContext, display: net.minecraft.world.item.component.TooltipDisplay, builder: java.util.function.Consumer<Component>, flag: TooltipFlag) {
        builder.accept(translatable("item.indrev.tier_upgrade_${to.toString().lowercase(Locale.getDefault())}.tooltip").withStyle(ChatFormatting.GREEN))
        super.appendHoverText(stack, context, display, builder, flag)
    }

    override fun useOn(context: UseOnContext): InteractionResult {
        val world = context.level
        if (world.isClientSide) return InteractionResult.PASS
        val blockPos = context.clickedPos
        val state = world.getBlockState(blockPos)
        val block = state.block as? MachineBlock ?: return InteractionResult.PASS
        val blockEntity = world.getBlockEntity(blockPos) as? MachineBlockEntity<*> ?: return InteractionResult.PASS
        if (block.tier == from) {
            if (!blockEntity.registry.upgradeable) return InteractionResult.PASS
            
            val inventoryTag = blockEntity.inventoryComponent?.writeNbt(CompoundTag())
            blockEntity.inventoryComponent?.inventory?.clearContent()
            val fluidTag = blockEntity.fluidComponent?.toTag(CompoundTag())
            val temperatureTag = blockEntity.temperatureComponent?.writeNbt(CompoundTag())
            val energy = blockEntity.energy

            var newState = blockEntity.registry.block(to).defaultBlockState()
            if (state.hasProperty(FacingMachineBlock.FACING))
                newState = newState.setValue(FacingMachineBlock.FACING, state.getValue(FacingMachineBlock.FACING))
            else if (state.hasProperty(HorizontalFacingMachineBlock.HORIZONTAL_FACING))
                newState = newState.setValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING, state.getValue(HorizontalFacingMachineBlock.HORIZONTAL_FACING))
            world.setBlockAndUpdate(blockPos, newState)

            val upgradedBlockEntity = world.getBlockEntity(blockPos) as? MachineBlockEntity<*>
                ?: throw RuntimeException("This should never happen, what the fuck")
            upgradedBlockEntity.energy = energy
            upgradedBlockEntity.inventoryComponent?.readNbt(inventoryTag)
            upgradedBlockEntity.fluidComponent?.fromTag(fluidTag)
            upgradedBlockEntity.temperatureComponent?.readNbt(temperatureTag)

            context.player?.getItemInHand(context.hand)?.shrink(1)
            return InteractionResult.SUCCESS
        }
        return super.useOn(context)
    }

    companion object {
        fun fromTier(tier: Tier): IRMachineUpgradeItem {
            return when (tier) {
                Tier.MK1 -> IRItemRegistry.TIER_UPGRADE_MK2
                Tier.MK2 -> IRItemRegistry.TIER_UPGRADE_MK3
                Tier.MK3 -> IRItemRegistry.TIER_UPGRADE_MK4
                else -> error("no upgrade available")
            }
        }
    }
}