package me.steven.indrev.fluids

import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderingRegistry
import net.minecraft.client.color.block.BlockTintSources
import net.minecraft.client.renderer.block.FluidModel
import net.minecraft.client.resources.model.sprite.Material
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.resources.Identifier
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.item.BucketItem
import net.minecraft.world.item.Item
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.LiquidBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.material.FlowingFluid
import net.minecraft.world.level.material.Fluid
import net.minecraft.world.level.material.FluidState

abstract class BaseFluid(
    val identifier: Identifier,
    val block: () -> LiquidBlock,
    private val bucketItem: () -> BucketItem?,
    val color: Int
) : FlowingFluid() {
    override fun createLegacyBlock(state: FluidState): BlockState = block().defaultBlockState().setValue(
        LiquidBlock.LEVEL, getLegacyLevel(state)
    )

    override fun getBucket(): Item = bucketItem()!!

    override fun getDropOff(world: LevelReader): Int = 1

    override fun getTickDelay(world: LevelReader): Int = 5

    override fun canConvertToSource(world: ServerLevel): Boolean = false

    override fun getSlopeFindDistance(world: LevelReader): Int = 2

    override fun canBeReplacedWith(
        state: FluidState,
        world: BlockGetter,
        pos: BlockPos,
        fluid: Fluid,
        direction: Direction
    ): Boolean = false

    override fun getExplosionResistance(): Float = 100F

    override fun beforeDestroyingBlock(world: LevelAccessor, pos: BlockPos, state: BlockState) {
        val blockEntity = if (state.hasBlockEntity()) world.getBlockEntity(pos) else null
        Block.dropResources(state, world, pos, blockEntity)
    }

    override fun isSame(fluid: Fluid): Boolean = fluid == flowing || fluid == source

    fun registerRender(fluidType: FluidType) {
        val stillMaterial = Material(fluidType.stillId)
        val flowMaterial = Material(fluidType.flowId)
        val overlayMaterial = if (fluidType == FluidType.WATER) Material(Identifier.parse("block/water_overlay")) else stillMaterial
        val model = FluidModel.Unbaked(stillMaterial, flowMaterial, overlayMaterial, BlockTintSources.constant(color))
        FluidRenderingRegistry.register(source, model)
        FluidRenderingRegistry.register(flowing, model)
    }

    class Flowing(
        identifier: Identifier,
        block: () -> LiquidBlock,
        bucketItem: () -> BucketItem?,
        color: Int,
        val still: () -> Still
    ) : BaseFluid(identifier, block, bucketItem, color) {
        override fun createFluidStateDefinition(builder: StateDefinition.Builder<Fluid, FluidState>) {
            super.createFluidStateDefinition(builder)
            builder.add(LEVEL)
        }

        override fun getFlowing(): Fluid = this

        override fun getSource(): Fluid = still()

        override fun getAmount(state: FluidState): Int = state.getValue(LEVEL)

        override fun isSource(state: FluidState): Boolean = false
    }

    class Still(
        identifier: Identifier,
        block: () -> LiquidBlock,
        bucketItem: () -> BucketItem?,
        color: Int,
        val flowing: () -> Flowing
    ) : BaseFluid(identifier, block, bucketItem, color) {
        override fun getAmount(state: FluidState): Int = 8

        override fun getFlowing(): Fluid = flowing()

        override fun getSource(): Fluid = this

        override fun isSource(state: FluidState): Boolean = true
    }
}
