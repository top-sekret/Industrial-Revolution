package me.steven.indrev.utils

import it.unimi.dsi.fastutil.longs.LongOpenHashSet
import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.api.sideconfigs.SideConfiguration
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.blocks.HeliostatBlock
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.gui.ScrewdriverScreenHandlerFactory
import me.steven.indrev.gui.screenhandlers.wrench.ScrewdriverScreenHandler
import me.steven.indrev.registry.IRBlockRegistry
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.nbt.LongTag
import me.steven.indrev.utils.literal
import net.minecraft.world.InteractionResult
import net.minecraft.world.level.block.Rotation
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level
import java.util.*

fun wrench(
    world: Level,
    pos: BlockPos,
    blockState: BlockState,
    blockEntity: BlockEntity?,
    player: Player?,
    stack: ItemStack
): InteractionResult {
    val block = blockState.block
    if (player?.isShiftKeyDown == true && block is MachineBlock) {
        block.writeNbtComponents(world, player, pos, blockState, blockEntity, stack)
        world.destroyBlock(pos, false, player)
    } else {
        val rotated = blockState.rotate(Rotation.CLOCKWISE_90)
        if (rotated == blockState) return InteractionResult.PASS
        world.setBlockAndUpdate(pos, rotated)
    }
    return InteractionResult.sidedSuccess(world.isClientSide)
}

fun screwdriver(
    world: Level,
    pos: BlockPos,
    blockState: BlockState,
    blockEntity: BlockEntity?,
    player: Player?,
    stack: ItemStack
): InteractionResult {
    if (blockState.`is`(IRBlockRegistry.HELIOSTAT_BLOCK)) {
        val positions = LongOpenHashSet()
        positions.add(pos.asLong())
        HeliostatBlock.findConnectingHeliostats(pos, world, LongOpenHashSet(), positions)
        val tagList = stack.orCreateTag.getList("SelectedHeliostats", 4)
        positions.forEach { long -> tagList.add(LongTag.valueOf(long)) }
        stack.orCreateTag.put("SelectedHeliostats", tagList)
        player?.displayClientMessage(literal("Click on Solar Power Plant Tower to link the Heliostats."), true)
    } else if (blockEntity is MachineBlockEntity<*>) {
        if (ConfigurationType.getTypes(blockEntity).isNotEmpty()) {
            val map = EnumMap<ConfigurationType, SideConfiguration>(ConfigurationType::class.java)
            map[ConfigurationType.ITEM] = if (blockEntity.isConfigurable(ConfigurationType.ITEM)) blockEntity.getCurrentConfiguration(ConfigurationType.ITEM) else SideConfiguration.EMPTY_ITEM
            map[ConfigurationType.FLUID] = if (blockEntity.isConfigurable(ConfigurationType.FLUID)) blockEntity.getCurrentConfiguration(ConfigurationType.FLUID) else SideConfiguration.EMPTY_FLUID
            map[ConfigurationType.ENERGY] = if (blockEntity.isConfigurable(ConfigurationType.ENERGY)) blockEntity.getCurrentConfiguration(ConfigurationType.ENERGY) else SideConfiguration.EMPTY_ENERGY
            player?.openMenu(ScrewdriverScreenHandlerFactory({ syncId, inv, ctx -> ScrewdriverScreenHandler(syncId, inv, ctx, map) }, pos, blockEntity))
            return InteractionResult.sidedSuccess(world.isClientSide)
        }
    }
    return InteractionResult.PASS
}