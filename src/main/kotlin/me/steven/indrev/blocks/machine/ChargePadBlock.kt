package me.steven.indrev.blocks.machine

import me.steven.indrev.api.machines.Tier
import me.steven.indrev.blockentities.storage.ChargePadBlockEntity
import me.steven.indrev.registry.MachineRegistry
import me.steven.indrev.utils.energyOf
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.InsideBlockEffectApplier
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
import net.minecraft.world.level.Level
import java.util.stream.Stream
import java.util.function.Consumer

class ChargePadBlock(registry: MachineRegistry, settings: Properties, tier: Tier) :
    HorizontalFacingMachineBlock(registry, settings, tier, null, null) {

    override fun getCollisionShape(
        state: BlockState,
        level: net.minecraft.world.level.BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape =
        when (state.getValue(HORIZONTAL_FACING)) {
            Direction.NORTH -> FACING_NORTH
            Direction.SOUTH -> FACING_SOUTH
            Direction.EAST -> FACING_EAST
            Direction.WEST -> FACING_WEST
            else -> FACING_NORTH
        }

    // 26.2: the selection outline reads getShape (not getCollisionShape); mirror the custom shape
    // so the outline matches (1.20's getOutlineShape was ported to getCollisionShape).
    override fun getShape(
        state: BlockState,
        level: net.minecraft.world.level.BlockGetter,
        pos: BlockPos,
        context: CollisionContext
    ): VoxelShape = getCollisionShape(state, level, pos, context)

    override fun useItemOn(
        itemStack: ItemStack,
        state: BlockState,
        world: Level,
        pos: BlockPos,
        player: Player,
        hand: InteractionHand,
        hit: BlockHitResult
    ): InteractionResult {
        val blockEntity = world.getBlockEntity(pos) as? ChargePadBlockEntity ?: return InteractionResult.PASS
        val inventory = blockEntity.inventoryComponent?.inventory ?: return InteractionResult.PASS
        val machineStack = inventory.getItem(0)
        if (!machineStack.isEmpty) {
            player.inventory.add(machineStack)
            return InteractionResult.SUCCESS
        }
        if (energyOf(player.inventory, player.inventory.selectedSlot) != null) {
            inventory.setItem(0, itemStack)
            player.setItemInHand(hand, ItemStack.EMPTY)
            return InteractionResult.SUCCESS
        }
        return InteractionResult.PASS
    }

    override fun useWithoutItem(
        state: BlockState,
        world: Level,
        pos: BlockPos,
        player: Player,
        hit: BlockHitResult
    ): InteractionResult {
        val blockEntity = world.getBlockEntity(pos) as? ChargePadBlockEntity ?: return InteractionResult.PASS
        val inventory = blockEntity.inventoryComponent?.inventory ?: return InteractionResult.PASS
        val machineStack = inventory.getItem(0)
        if (!machineStack.isEmpty) {
            player.inventory.add(machineStack)
            return InteractionResult.SUCCESS
        }
        return InteractionResult.PASS
    }

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState? {
        super.getStateForPlacement(ctx)
        val dir = ctx.getNearestLookingDirections().firstOrNull { it.axis != Direction.Axis.Y } ?: Direction.NORTH
        return this.defaultBlockState().setValue(HORIZONTAL_FACING, dir)
    }

    override fun entityInside(
        state: BlockState,
        level: Level,
        pos: BlockPos,
        entity: Entity,
        effectApplier: InsideBlockEffectApplier,
        isPrecise: Boolean
    ) {
        if (entity is Player || entity is ArmorStand) {
            val blockEntity = level.getBlockEntity(pos) as? ChargePadBlockEntity ?: return
            blockEntity.hasCollided = true
        }
    }

    override fun appendExtraTooltip(builder: Consumer<Component>) {
        builder.accept(translatable("block.indrev.charge_pad_mk4.tooltip").withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC))
    }

    companion object {
        private val FACING_NORTH: VoxelShape = Stream.of(
            box(1.0, 0.0, 1.0, 15.0, 0.1, 15.0),
            box(1.25, 0.0, 1.25, 14.75, 0.3, 14.75),
            box(7.0, 0.0, 2.0, 9.0, 15.0, 4.0),
            box(8.0, 15.0, 2.0, 9.0, 15.5, 3.0),
            box(7.0, 15.0, 2.0, 8.0, 15.5, 3.0),
            box(7.0, 15.0, 3.0, 8.0, 15.2, 4.0),
            box(8.0, 15.0, 3.0, 9.0, 15.2, 4.0)
        ).reduce { v1: VoxelShape, v2: VoxelShape -> Shapes.join(v1, v2, BooleanOp.OR) }.orElseThrow()
        private val FACING_SOUTH: VoxelShape = Stream.of(
            box(1.0, 0.0, 1.0, 15.0, 0.1, 15.0),
            box(1.25, 0.0, 1.25, 14.75, 0.3, 14.75),
            box(7.0, 0.0, 12.0, 9.0, 15.0, 14.0),
            box(7.0, 15.0, 13.0, 8.0, 15.5, 14.0),
            box(8.0, 15.0, 13.0, 9.0, 15.5, 14.0),
            box(8.0, 15.0, 12.0, 9.0, 15.2, 13.0),
            box(7.0, 15.0, 12.0, 8.0, 15.2, 13.0)
        ).reduce { v1: VoxelShape, v2: VoxelShape -> Shapes.join(v1, v2, BooleanOp.OR) }.orElseThrow()
        private val FACING_WEST: VoxelShape = Stream.of(
            box(1.0, 0.0, 1.0, 15.0, 0.1, 15.0),
            box(1.25, 0.0, 1.25, 14.75, 0.3, 14.75),
            box(2.0, 0.0, 7.0, 4.0, 15.0, 9.0),
            box(2.0, 15.0, 7.0, 3.0, 15.5, 8.0),
            box(2.0, 15.0, 8.0, 3.0, 15.5, 9.0),
            box(3.0, 15.0, 8.0, 4.0, 15.2, 9.0),
            box(3.0, 15.0, 7.0, 4.0, 15.2, 8.0)
        ).reduce { v1: VoxelShape, v2: VoxelShape -> Shapes.join(v1, v2, BooleanOp.OR) }.orElseThrow()
        private val FACING_EAST: VoxelShape = Stream.of(
            box(1.0, 0.0, 1.0, 15.0, 0.1, 15.0),
            box(1.25, 0.0, 1.25, 14.75, 0.3, 14.75),
            box(12.0, 0.0, 7.0, 14.0, 15.0, 9.0),
            box(13.0, 15.0, 8.0, 14.0, 15.5, 9.0),
            box(13.0, 15.0, 7.0, 14.0, 15.5, 8.0),
            box(12.0, 15.0, 7.0, 13.0, 15.2, 8.0),
            box(12.0, 15.0, 8.0, 13.0, 15.2, 9.0)
        ).reduce { v1: VoxelShape, v2: VoxelShape -> Shapes.join(v1, v2, BooleanOp.OR) }.orElseThrow()
    }
}
