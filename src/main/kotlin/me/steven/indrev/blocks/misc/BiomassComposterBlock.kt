package me.steven.indrev.blocks.misc

import me.steven.indrev.utils.sidedSuccess
import me.steven.indrev.utils.withId
import me.steven.indrev.blockentities.farms.BiomassComposterBlockEntity
import me.steven.indrev.registry.IRBlockRegistry
import me.steven.indrev.registry.IRItemRegistry
import me.steven.indrev.utils.bucket
import me.steven.indrev.utils.compostLayers
import net.minecraft.core.component.DataComponents
import net.minecraft.util.Prediction
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil
import net.minecraft.world.level.block.state.BlockBehaviour
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.ComposterBlock
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level

class BiomassComposterBlock(id: String) : Block(BlockBehaviour.Properties.ofFullCopy(Blocks.COMPOSTER).withId(id)), EntityBlock {

    init {
        this.registerDefaultState(stateDefinition.any().setValue(CLOSED, false))
    }

    override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity = BiomassComposterBlockEntity(pos, state)

    override fun <T : BlockEntity> getTicker(
        world: Level,
        state: BlockState,
        type: BlockEntityType<T>
    ): BlockEntityTicker<T>? {
        return if (world.isClientSide) null
        else BlockEntityTicker { _, _, state, blockEntity ->
            BiomassComposterBlockEntity.tick(
                state, blockEntity as? BiomassComposterBlockEntity ?: return@BlockEntityTicker
            )
        }
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(CLOSED)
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
        val stack = player.getItemInHand(hand)
        val blockEntity = world.getBlockEntity(pos) as? BiomassComposterBlockEntity ?: return InteractionResult.PASS
        val inHand = ContainerItemContext.ofPlayerHand(player, hand).find(FluidStorage.ITEM)
        val result = StorageUtil.move(inHand, blockEntity.fluidInv, { true }, bucket, null)
        if (result > 0) {
            blockEntity.setChanged()
            if (!world.isClientSide)
                blockEntity.sync()
            return sidedSuccess(world.isClientSide)
        } else if (stack.has(DataComponents.COMPOSTABLE) || stack.isEmpty) {
            compost(stack, player, blockEntity, world)
        } else if (state.getValue(CLOSED)) {
            world.setBlockAndUpdate(pos, state.setValue(CLOSED, false))
            if (!player.isCreative)
                player.inventory.placeItemBackInInventory(ItemStack(IRBlockRegistry.PLANKS), Prediction.PREDICTED)
        } else if (stack.`is`(IRBlockRegistry.PLANKS.asItem())) {
            world.setBlockAndUpdate(pos, state.setValue(CLOSED, true))
            if (!player.isCreative)
                stack.shrink(1)
        } else return InteractionResult.FAIL

        return sidedSuccess(world.isClientSide)
    }

    private fun compost(stack: ItemStack, player: Player, blockEntity: BiomassComposterBlockEntity, world: Level) {
        if (world.isClientSide) return
        if (blockEntity.itemInv.variant.isOf(IRItemRegistry.BIOMASS)) {
            player.inventory.placeItemBackInInventory(ItemStack(IRItemRegistry.BIOMASS), Prediction.SERVER_ONLY)
            blockEntity.itemInv.variant = ItemVariant.blank()
            blockEntity.itemInv.amount = 0

            blockEntity.setChanged()
            blockEntity.sync()
        } else if (blockEntity.biomassLevel < 7 && !stack.isEmpty) {
            // 26.3: compostLayers() is the weighted loot draw for this item (0 or 1)
            val layers = stack.compostLayers(world)
            if (!player.isCreative)
                stack.shrink(1)
            var leveledUp = false
            if (layers > 0) {
                blockEntity.biomassLevel++
                blockEntity.setChanged()
                blockEntity.sync()
                leveledUp = true
            }
            world.levelEvent(1500, blockEntity.blockPos, if (leveledUp) 1 else 0)
        }
    }

    companion object {
        val CLOSED: BooleanProperty = BooleanProperty.create("closed")
    }
}