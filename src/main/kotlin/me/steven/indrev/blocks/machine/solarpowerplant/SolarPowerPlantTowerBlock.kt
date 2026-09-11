package me.steven.indrev.blocks.machine.solarpowerplant

import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.blockentities.solarpowerplant.HeliostatBlockEntity
import me.steven.indrev.blockentities.solarpowerplant.SolarPowerPlantTowerBlockEntity
import me.steven.indrev.blocks.misc.HorizontalFacingBlock
import me.steven.indrev.components.multiblock.definitions.SolarPowerPlantTowerStructureDefinition
import me.steven.indrev.gui.IRScreenHandlerFactory
import me.steven.indrev.gui.screenhandlers.machines.SolarPowerPlantTowerScreenHandler
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.entity.player.Player
import net.minecraft.nbt.LongTag
import me.steven.indrev.utils.literal
import me.steven.indrev.utils.translatable
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level

class SolarPowerPlantTowerBlock(settings: Properties) : HorizontalFacingBlock(settings), EntityBlock {

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = SolarPowerPlantTowerBlockEntity(pos, state)

    override fun <T : BlockEntity?> getTicker(
        world: Level,
        state: BlockState?,
        type: BlockEntityType<T>?
    ): BlockEntityTicker<T>? {
        return if (world.isClientSide) null
        else return BlockEntityTicker { world, pos, state, blockEntity -> SolarPowerPlantTowerBlockEntity.tick(world, pos, state, blockEntity as? SolarPowerPlantTowerBlockEntity ?: return@BlockEntityTicker) }
    }

    override fun use(
        state: BlockState,
        world: Level,
        pos: BlockPos,
        player: Player,
        hand: InteractionHand,
        hit: BlockHitResult?
    ): InteractionResult {
        if (!world.isClientSide) {
            val stack = player.getItemInHand(hand)
            if (stack.`is`(IndustrialRevolution.SCREWDRIVER_TAG) && stack.orCreateTag.contains("SelectedHeliostats")) {
                val positions = stack.tag!!.getList("SelectedHeliostats", 4)?.map { BlockPos.of((it as LongTag).getAsLong()) }
                val receivers = SolarPowerPlantTowerStructureDefinition.getSolarReceiverPositions(pos, state)

                positions?.forEach { p ->
                    val heliostat = world.getBlockEntity(p) as HeliostatBlockEntity
                    val target = receivers.minByOrNull { it.distManhattan(p) } ?: return@forEach
                    heliostat.targetBlock = target
                    heliostat.setChanged()
                    heliostat.sync()
                }
                player.displayClientMessage(literal("Linked Heliostats!"), true)
            } else {
                val blockEntity = world.getBlockEntity(pos) as? SolarPowerPlantTowerBlockEntity ?: return InteractionResult.PASS
                if (!blockEntity.multiblockComponent.isBuilt(world, pos, state)) {
                    player.displayClientMessage(translatable("text.multiblock.not_built"), true)
                    blockEntity.multiblockComponent.toggleRender(player.isShiftKeyDown)
                    blockEntity.setChanged()
                    blockEntity.sync()
                } else
                    player.openMenu(IRScreenHandlerFactory(::SolarPowerPlantTowerScreenHandler, pos))
            }
        }
        return InteractionResult.sidedSuccess(world.isClientSide)
    }
}