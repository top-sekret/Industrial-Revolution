package me.steven.indrev.blocks.models.pipes

import me.steven.indrev.IndustrialRevolutionClient
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.networks.EndpointData
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.client.node.ClientServoNodeInfo
import me.steven.indrev.networks.client.node.to
import me.steven.indrev.utils.blockSpriteId
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.resources.Identifier
import net.minecraft.core.Direction
import java.util.Locale

class FluidPipeBlockStateModel(tier: Tier) : BasePipeBlockStateModel(tier, "fluid_pipe") {
    override val spriteIdCollection = mutableListOf(
        blockSpriteId("block/fluid_pipe_center_${tier.toString().lowercase()}"),
        blockSpriteId("block/fluid_pipe_side_${tier.toString().lowercase()}"),
        blockSpriteId("block/servo_retriever"),
        blockSpriteId("block/servo_output")
    )

    val retrieverServoMeshes = arrayOfNulls<Mesh>(6)
    val outputServoMeshes = arrayOfNulls<Mesh>(6)

    override fun bake(loader: ModelBaker) {
        super.bake(loader)

        bakeServoMeshes(retrieverServoMeshes, loader, identifier("block/servo_retriever"))
        bakeServoMeshes(outputServoMeshes, loader, identifier("block/servo_output"))
    }

    private fun bakeServoMeshes(target: Array<Mesh?>, loader: ModelBaker, modelId: Identifier) {
        target[0] = buildDefaultMesh(0, loader, modelId, rotationOf(com.mojang.math.Quadrant.R270, com.mojang.math.Quadrant.R0)) // NORTH
        target[1] = buildDefaultMesh(1, loader, modelId, rotationOf(com.mojang.math.Quadrant.R270, com.mojang.math.Quadrant.R90)) // EAST
        target[2] = buildDefaultMesh(2, loader, modelId, rotationOf(com.mojang.math.Quadrant.R270, com.mojang.math.Quadrant.R180)) // SOUTH
        target[3] = buildDefaultMesh(3, loader, modelId, rotationOf(com.mojang.math.Quadrant.R270, com.mojang.math.Quadrant.R270)) // WEST
        target[4] = buildDefaultMesh(4, loader, modelId, rotationOf(com.mojang.math.Quadrant.R180, com.mojang.math.Quadrant.R0)) // UP
        target[5] = buildDefaultMesh(5, loader, modelId, rotationOf(com.mojang.math.Quadrant.R0, com.mojang.math.Quadrant.R0)) // DOWN
    }

    override fun emitQuads(
        emitter: net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter,
        level: net.minecraft.client.renderer.block.BlockAndTintGetter,
        pos: net.minecraft.core.BlockPos,
        state: net.minecraft.world.level.block.state.BlockState,
        random: net.minecraft.util.RandomSource,
        cull: java.util.function.Predicate<Direction?>
    ) {
        super.emitQuads(emitter, level, pos, state, random, cull)
        IndustrialRevolutionClient.CLIENT_NETWORK_STATE[Network.Type.FLUID]?.get(pos)?.to<ClientServoNodeInfo>()?.servos?.forEach { (dir, type) ->
            val index = when (dir!!) {
                Direction.DOWN -> 5
                Direction.UP -> 4
                Direction.NORTH -> 0
                Direction.SOUTH -> 2
                Direction.WEST -> 3
                Direction.EAST -> 1
            }

            val mesh = when (type) {
                EndpointData.Type.RETRIEVER -> retrieverServoMeshes
                EndpointData.Type.OUTPUT -> outputServoMeshes
                else -> return@forEach
            }[index]
            mesh?.outputTo(emitter)
        }
    }
}
