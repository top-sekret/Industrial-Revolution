package me.steven.indrev.blockentities.crafters

import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState
import net.minecraft.client.renderer.state.level.CameraRenderState
import com.mojang.blaze3d.vertex.PoseStack

class FluidInfuserBlockEntityRenderer : BlockEntityRenderer<FluidInfuserBlockEntity, BlockEntityRenderState> {
    override fun createRenderState(): BlockEntityRenderState = BlockEntityRenderState()

    override fun submit(state: BlockEntityRenderState, poseStack: PoseStack, collector: SubmitNodeCollector, camera: CameraRenderState) {
        // fluid rendering is disabled (same as before the 26.2 port)
    }
}
