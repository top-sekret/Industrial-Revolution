package me.steven.indrev.blocks.machine.solarpowerplant

import net.minecraft.server.level.ServerPlayer
import me.steven.indrev.utils.sidedSuccess
import me.steven.indrev.IndustrialRevolution
import me.steven.indrev.blockentities.solarpowerplant.HeliostatBlockEntity
import me.steven.indrev.blockentities.solarpowerplant.SolarPowerPlantTowerBlockEntity
import me.steven.indrev.blocks.misc.HorizontalFacingBlock
import me.steven.indrev.components.multiblock.definitions.SolarPowerPlantTowerStructureDefinition
import me.steven.indrev.gui.IRScreenHandlerFactory
import me.steven.indrev.components.IRDataComponents
import me.steven.indrev.gui.screenhandlers.machines.SolarPowerPlantTowerScreenHandler
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.entity.player.Player
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.LongTag
import me.steven.indrev.utils.literal
import me.steven.indrev.utils.translatable
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level
import net.minecraft.world.item.ItemStack

class SolarPowerPlantTowerBlock(settings: Properties) : HorizontalFacingBlock(settings), EntityBlock {

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = SolarPowerPlantTowerBlockEntity(pos, state)

    override fun <T : BlockEntity> getTicker(
        world: Level,
        state: BlockState,
        type: BlockEntityType<T>
    ): BlockEntityTicker<T>? {
        return if (world.isClientSide) null
        else return BlockEntityTicker { world, pos, state, blockEntity -> SolarPowerPlantTowerBlockEntity.tick(world, pos, state, blockEntity as? SolarPowerPlantTowerBlockEntity ?: return@BlockEntityTicker) }
    }

    override fun useItemOn(
        itemStack: ItemStack,
        state: BlockState,
        world: Level,
        pos: BlockPos,
        player: Player,
        hand: InteractionHand,
        hit: BlockHitResult
    ): InteractionResult {
        if (!world.isClientSide) {
            val stack = player.getItemInHand(hand)
            val selected = stack.components.getOrDefault(IRDataComponents.SELECTED_HELIOSTATS, ListTag())
            if (stack.`is`(IndustrialRevolution.SCREWDRIVER_TAG) && !selected.isEmpty) {
                val positions = selected.map { BlockPos.of((it as LongTag).value) }
                val receivers = SolarPowerPlantTowerStructureDefinition.getSolarReceiverPositions(pos, state)

                positions?.forEach { p ->
                    val heliostat = world.getBlockEntity(p) as HeliostatBlockEntity
                    val target = receivers.minByOrNull { it.distManhattan(p) } ?: return@forEach
                    heliostat.targetBlock = target
                    heliostat.setChanged()
                    heliostat.sync()
                }
                player.sendOverlayMessage(literal("Linked Heliostats!"))
            } else {
                openTowerMenu(world, pos, state, player)
            }
        }
        return sidedSuccess(world.isClientSide)
    }

    override fun useWithoutItem(
        state: BlockState,
        world: Level,
        pos: BlockPos,
        player: Player,
        hit: BlockHitResult
    ): InteractionResult {
        if (!world.isClientSide) {
            openTowerMenu(world, pos, state, player)
        }
        return sidedSuccess(world.isClientSide)
    }

    private fun openTowerMenu(world: Level, pos: BlockPos, state: BlockState, player: Player) {
        val blockEntity = world.getBlockEntity(pos) as? SolarPowerPlantTowerBlockEntity ?: return
        if (!blockEntity.multiblockComponent.isBuilt(world, pos, state)) {
            player.sendOverlayMessage(translatable("text.multiblock.not_built"))
            blockEntity.multiblockComponent.toggleRender(player.isShiftKeyDown)
            blockEntity.setChanged()
            blockEntity.sync()
        } else
            (player as? ServerPlayer)?.openMenu(IRScreenHandlerFactory(::SolarPowerPlantTowerScreenHandler, pos))
    }
}