package me.steven.indrev.blocks.machine

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.miningrig.MiningRigBlockEntity
import me.steven.indrev.config.IRConfig
import me.steven.indrev.gui.screenhandlers.machines.MiningRigComputerScreenHandler
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.*
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerLevel
import net.minecraft.network.chat.Component
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level

class MiningRigBlock(registry: MachineRegistry, settings: Properties, tier: Tier) : HorizontalFacingMachineBlock(
    registry,
    settings,
    tier,
    IRConfig.machines.miner,
    ::MiningRigComputerScreenHandler,
) {
    override fun appendHoverText(
        stack: ItemStack?,
        view: BlockGetter?,
        tooltip: MutableList<Component>?,
        options: TooltipFlag?
    ) {
        super.appendHoverText(stack, view, tooltip, options)
        tooltip?.add(
            translatable("block.indrev.mining_rig.tooltip").withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC)
        )
    }

    override fun neighborChanged(
        state: BlockState?,
        world: Level?,
        pos: BlockPos?,
        block: Block?,
        fromPos: BlockPos?,
        notify: Boolean
    ) {
        super.neighborChanged(state, world, pos, block, fromPos, notify)

        if (world is ServerLevel) {
            val (x,y, z) = fromPos!!.subtract(pos)
            val dir = Direction.fromDelta(x,y, z) ?: return
            if (itemStorageOf(world, fromPos, dir) != null) {
                val blockEntity = world.getBlockEntity(pos) as? MiningRigBlockEntity ?: return
                blockEntity.storageDirections.addAll(Direction.values())
            }
        }
    }
}