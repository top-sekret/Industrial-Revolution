package me.steven.indrev.blockentities.storage

import me.steven.indrev.utils.drawFluidInTank
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.feature.ModelFeatureRenderer
import net.minecraft.client.renderer.state.level.CameraRenderState
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.phys.Vec3

class TankRenderState : BlockEntityRenderState() {
        var fluid: FluidVariant? = null
        var fill: Float = 0f
        // 26.2: BaseFluid.color is gone; the tint comes from the Fabric transfer client API
        // (biome aware for water, fluid-defined for lava and friends).
        var fluidColor: Int = 0xFFFFFF
    }

class TankBlockEntityRenderer : BlockEntityRenderer<TankBlockEntity, TankRenderState> {

    override fun createRenderState(): TankRenderState = TankRenderState()

    override fun extractRenderState(
        entity: TankBlockEntity,
        state: TankRenderState,
        tickDelta: Float,
        cameraPosition: Vec3,
        breakProgress: ModelFeatureRenderer.CrumblingOverlay?
    ) {
        super.extractRenderState(entity, state, tickDelta, cameraPosition, breakProgress)
        val tank = entity.fluidComponent[0]
        if (tank.isEmpty) {
            state.fluid = null
            return
        }
        state.fluid = tank.variant
        state.fill = tank.amount / tank.capacity.toFloat()
        // Level is not a BlockAndTintGetter in 26.2; ClientLevel is (client-only context here)
        state.fluidColor = FluidVariantRendering.getColor(tank.variant, entity.level as? net.minecraft.client.renderer.block.BlockAndTintGetter, entity.blockPos)
    }

    override fun submit(state: TankRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        val fluid = state.fluid ?: return
        drawFluidInTank(poseStack, collector, fluid, state.fill, state.fluidColor)
    }
}
