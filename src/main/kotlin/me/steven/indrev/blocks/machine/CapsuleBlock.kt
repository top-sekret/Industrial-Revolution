package me.steven.indrev.blocks.machine

import me.steven.indrev.blockentities.laser.CapsuleBlockEntity
import me.steven.indrev.recipes.machines.LaserRecipe
import net.fabricmc.fabric.api.`object`.builder.v1.block.FabricBlockSettings
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionHand
import net.minecraft.world.Containers
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level

class CapsuleBlock : Block(FabricBlockSettings.copyOf(Blocks.GLASS).requiresCorrectToolForDrops().noOcclusion().strength(1f, 1f)), EntityBlock {
    override fun use(
        state: BlockState?,
        world: Level,
        pos: BlockPos?,
        player: Player,
        hand: InteractionHand?,
        hit: BlockHitResult?
    ): InteractionResult {
        if (!world.isClientSide && hand == InteractionHand.MAIN_HAND) {
            val stack = player.getItemInHand(hand)
            val recipe = LaserRecipe.TYPE.getMatchingRecipe(world as ServerLevel, stack)
                .firstOrNull { it.matches(stack, emptyList()) }
            val blockEntity = world.getBlockEntity(pos) as? CapsuleBlockEntity ?: return InteractionResult.PASS
            if (recipe != null && blockEntity.inventory[0].isEmpty) {
                player.setItemInHand(hand, ItemStack.EMPTY)
                blockEntity.inventory[0] = stack
            } else if (!blockEntity.inventory[0].isEmpty) {
                val itemStack = blockEntity.inventory[0]
                itemStack.tag = null
                player.inventory?.add(itemStack)
                blockEntity.inventory[0] = ItemStack.EMPTY
            } else
                return InteractionResult.PASS
            world.blockUpdated(pos, this)
            blockEntity.setChanged()
            blockEntity.sync()
            return InteractionResult.SUCCESS
        }
        return InteractionResult.PASS
    }

    override fun onRemove(
        state: BlockState?,
        world: Level,
        pos: BlockPos,
        newState: BlockState?,
        moved: Boolean
    ) {
        val blockEntity = world.getBlockEntity(pos) as? CapsuleBlockEntity
        if (blockEntity != null)
            Containers.dropContents(world, pos, blockEntity.inventory)
        super.onRemove(state, world, pos, newState, moved)
    }

    override fun isSignalSource(state: BlockState?): Boolean = true

    override fun getSignal(
        state: BlockState?,
        world: BlockGetter,
        pos: BlockPos,
        direction: Direction?
    ): Int {
        val blockEntity = world.getBlockEntity(pos) as? CapsuleBlockEntity ?: return 0
        if (blockEntity.level!!.isClientSide) return 0
        val stack = blockEntity.inventory[0]
        val recipe = LaserRecipe.TYPE.getMatchingRecipe(world as ServerLevel, stack)
            .firstOrNull { it.matches(stack, emptyList()) }
        return if (recipe == null) 15
        else 0
    }

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = CapsuleBlockEntity(pos, state)

    override fun <T : BlockEntity?> getTicker(
        world: Level,
        state: BlockState?,
        type: BlockEntityType<T>?
    ): BlockEntityTicker<T>? {
        return if (world.isClientSide) null
        else BlockEntityTicker { world, pos, state, blockEntity ->
            CapsuleBlockEntity.tick(world, pos, state, blockEntity as CapsuleBlockEntity)
        }
    }
}