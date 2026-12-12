package me.steven.indrev.blocks.models

import me.steven.indrev.blockentities.storage.LazuliFluxContainerBlockEntity
import me.steven.indrev.utils.blockSpriteId
import net.fabricmc.fabric.api.client.renderer.v1.Renderer
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter
import net.minecraft.client.renderer.block.BlockAndTintGetter
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import java.util.function.Predicate

class LazuliFluxContainerBlockStateModel(id: String) : MachineBlockStateModel("lazuli_flux_container") {

    init {
        overlayIds.addAll(
            arrayOf(
                blockSpriteId("block/lazuli_flux_container"),
                blockSpriteId("block/lazuli_flux_container_input"),
                blockSpriteId("block/lazuli_flux_container_output"),
                blockSpriteId("block/lazuli_flux_container_item_lf_level"),
                blockSpriteId("block/${id}_overlay")
            )
        )
    }

    private val color: Int = when (id.last()) {
        '1' -> 0xffbb19
        '2' -> 0x5d3dff
        '3' -> 0xfd47ff
        else -> 0xff4070
    }

    override fun buildDefaultMesh() {
        val builder = Renderer.get().mutableMesh()
        val emitter = builder.emitter()

        for (direction in Direction.values()) {
            emitter.draw(direction, baseSprite!!, -1)
            if (overlays[4] != null) emitter.draw(direction, overlays[4]!!, -1)
        }
        defaultMesh = builder.immutableCopy()
    }

    override fun emitQuads(
        emitter: QuadEmitter,
        level: BlockAndTintGetter,
        pos: BlockPos,
        state: BlockState,
        random: RandomSource,
        cull: Predicate<Direction?>
    ) {
        super.emitQuads(emitter, level, pos, state, random, cull)
        val blockEntity = level.getBlockEntity(pos) as? LazuliFluxContainerBlockEntity ?: return

        blockEntity.transferConfig.forEach { side, mode ->
            val rotY = facingRotationY(state)
            if (mode.input && overlays[1] != null) {
                emitter.draw(side, overlays[1]!!, -1, rotY)
            } else if (mode.output && overlays[2] != null) {
                emitter.draw(side, overlays[2]!!, -1, rotY)
            }
        }
    }

    fun emitItemQuads(emitter: QuadEmitter) {
        if (overlays[3] == null) return
        val sprite = overlays[3]!!
        val c = 255 shl 24 or color
        emitter.draw(Direction.NORTH, sprite, c)
        emitter.draw(Direction.SOUTH, sprite, c)
        emitter.draw(Direction.EAST, sprite, c)
        emitter.draw(Direction.WEST, sprite, c)
    }
}
