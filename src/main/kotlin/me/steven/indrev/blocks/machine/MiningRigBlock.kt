package me.steven.indrev.blocks.machine

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.miningrig.MiningRigBlockEntity
import me.steven.indrev.config.IRConfig
import me.steven.indrev.gui.screenhandlers.machines.MiningRigComputerScreenHandler
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.*
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.redstone.Orientation
import net.minecraft.network.chat.Component
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.Level
import java.util.function.Consumer

class MiningRigBlock(registry: MachineRegistry, settings: Properties, tier: Tier) : HorizontalFacingMachineBlock(
    registry,
    settings,
    tier,
    IRConfig.machines.miner,
    ::MiningRigComputerScreenHandler,
) {
    override fun appendExtraTooltip(builder: Consumer<Component>) {
        builder.accept(translatable("block.indrev.mining_rig.tooltip").withStyle(net.minecraft.ChatFormatting.BLUE, net.minecraft.ChatFormatting.ITALIC))
    }

    override fun neighborChanged(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        block: Block,
        orientation: Orientation?,
        movedByPiston: Boolean
    ) {
        super.neighborChanged(state, level, pos, block, orientation, movedByPiston)

        if (level is ServerLevel) {
            val hasStorage = Direction.values().any { dir -> itemStorageOf(level, pos.relative(dir), dir.opposite) != null }
            if (hasStorage) {
                val blockEntity = level.getBlockEntity(pos) as? MiningRigBlockEntity ?: return
                blockEntity.storageDirections.addAll(Direction.values())
            }
        }
    }
}
