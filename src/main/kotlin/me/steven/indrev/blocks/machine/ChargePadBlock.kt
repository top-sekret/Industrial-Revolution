package me.steven.indrev.blocks.machine

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.storage.ChargePadBlockEntity
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.energyOf
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.decoration.ArmorStand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.item.ItemStack
import net.minecraft.network.chat.Component
import me.steven.indrev.utils.translatable
import net.minecraft.world.InteractionResult
import net.minecraft.ChatFormatting
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.shapes.BooleanOp
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.phys.shapes.VoxelShape
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import java.util.*
import java.util.stream.Stream

class ChargePadBlock(registry: MachineRegistry, settings: Properties, tier: Tier) :
    HorizontalFacingMachineBlock(registry, settings, tier, null, null) {

    override fun getShape(
        state: BlockState,
        world: BlockGetter?,
        pos: BlockPos?,
        context: CollisionContext?
    ): VoxelShape =
        when (state.getValue(HORIZONTAL_FACING)) {
            Direction.NORTH -> FACING_NORTH
            Direction.SOUTH -> FACING_SOUTH
            Direction.EAST -> FACING_EAST
            Direction.WEST -> FACING_WEST
            else -> FACING_NORTH
        }

    override fun use(state: BlockState?, world: Level, pos: BlockPos?, player: Player?, hand: InteractionHand?, hit: BlockHitResult?): InteractionResult {
        val blockEntity = world.getBlockEntity(pos) as? ChargePadBlockEntity ?: return InteractionResult.PASS
        val inventory = blockEntity.inventoryComponent?.inventory ?: return InteractionResult.PASS
        val machineStack = inventory.getItem(0)
        if (!machineStack.isEmpty) {
            player?.inventory?.add(machineStack)
            return InteractionResult.SUCCESS
        }
        val handStack = player?.mainHandItem
        if (energyOf(player?.inventory, player?.inventory?.selected?: return InteractionResult.PASS) != null) {
            inventory.setItem(0, handStack)
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY)
            return InteractionResult.SUCCESS
        }
        return InteractionResult.PASS
    }

    override fun getStateForPlacement(ctx: BlockPlaceContext?): BlockState? {
        super.getStateForPlacement(ctx)
        return this.defaultBlockState().setValue(HORIZONTAL_FACING, ctx?.horizontalDirection)
    }

    override fun entityInside(state: BlockState?, world: Level?, pos: BlockPos?, entity: Entity?) {
        if (entity is Player || entity is ArmorStand) {
            val blockEntity = world?.getBlockEntity(pos) as? ChargePadBlockEntity ?: return
            blockEntity.hasCollided = true
        }
    }

    override fun appendHoverText(stack: ItemStack?, view: BlockGetter?, tooltip: MutableList<Component>?, options: TooltipFlag?) {
        super.appendHoverText(stack, view, tooltip, options)
        tooltip?.add(translatable("block.indrev.charge_pad_mk4.tooltip").withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC))
    }

    companion object {
        private val FACING_NORTH = Stream.of(
            box(1.0, 0.0, 1.0, 15.0, 0.1, 15.0),
            box(1.25, 0.0, 1.25, 14.75, 0.3, 14.75),
            box(7.0, 0.0, 2.0, 9.0, 15.0, 4.0),
            box(8.0, 15.0, 2.0, 9.0, 15.5, 3.0),
            box(7.0, 15.0, 2.0, 8.0, 15.5, 3.0),
            box(7.0, 15.0, 3.0, 8.0, 15.2, 4.0),
            box(8.0, 15.0, 3.0, 9.0, 15.2, 4.0)
        ).reduce { v1: VoxelShape?, v2: VoxelShape? -> Shapes.join(v1, v2, BooleanOp.OR) }.orElse(null)
        private val FACING_SOUTH: VoxelShape = Stream.of(
            box(1.0, 0.0, 1.0, 15.0, 0.1, 15.0),
            box(1.25, 0.0, 1.25, 14.75, 0.3, 14.75),
            box(7.0, 0.0, 12.0, 9.0, 15.0, 14.0),
            box(7.0, 15.0, 13.0, 8.0, 15.5, 14.0),
            box(8.0, 15.0, 13.0, 9.0, 15.5, 14.0),
            box(8.0, 15.0, 12.0, 9.0, 15.2, 13.0),
            box(7.0, 15.0, 12.0, 8.0, 15.2, 13.0)
        ).reduce { v1: VoxelShape?, v2: VoxelShape? -> Shapes.join(v1, v2, BooleanOp.OR) }.orElse(null)
        private val FACING_WEST = Stream.of(
            box(1.0, 0.0, 1.0, 15.0, 0.1, 15.0),
            box(1.25, 0.0, 1.25, 14.75, 0.3, 14.75),
            box(2.0, 0.0, 7.0, 4.0, 15.0, 9.0),
            box(2.0, 15.0, 7.0, 3.0, 15.5, 8.0),
            box(2.0, 15.0, 8.0, 3.0, 15.5, 9.0),
            box(3.0, 15.0, 8.0, 4.0, 15.2, 9.0),
            box(3.0, 15.0, 7.0, 4.0, 15.2, 8.0)
        ).reduce { v1: VoxelShape?, v2: VoxelShape? -> Shapes.join(v1, v2, BooleanOp.OR) }.orElse(null)
        private val FACING_EAST = Stream.of(
            box(1.0, 0.0, 1.0, 15.0, 0.1, 15.0),
            box(1.25, 0.0, 1.25, 14.75, 0.3, 14.75),
            box(12.0, 0.0, 7.0, 14.0, 15.0, 9.0),
            box(13.0, 15.0, 8.0, 14.0, 15.5, 9.0),
            box(13.0, 15.0, 7.0, 14.0, 15.5, 8.0),
            box(12.0, 15.0, 7.0, 13.0, 15.2, 8.0),
            box(12.0, 15.0, 8.0, 13.0, 15.2, 9.0)
        ).reduce { v1: VoxelShape?, v2: VoxelShape? -> Shapes.join(v1, v2, BooleanOp.OR) }.orElse(null)
    }
}