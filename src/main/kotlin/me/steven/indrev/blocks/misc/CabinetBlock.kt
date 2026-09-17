package me.steven.indrev.blocks.misc

import me.steven.indrev.utils.sidedSuccess
import me.steven.indrev.blockentities.storage.CabinetBlockEntity
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerPlayer

class CabinetBlock(settings: Properties) : HorizontalFacingBlock(settings), EntityBlock {
    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = CabinetBlockEntity(pos, state)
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
            val blockEntity = world.getBlockEntity(pos) as? CabinetBlockEntity ?: return InteractionResult.PASS
            (player as? ServerPlayer)?.openMenu(blockEntity)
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
            val blockEntity = world.getBlockEntity(pos) as? CabinetBlockEntity ?: return InteractionResult.PASS
            (player as? ServerPlayer)?.openMenu(blockEntity)
        }
        return sidedSuccess(world.isClientSide)
    }
}