package me.steven.indrev.blocks.models.pipes

import me.steven.indrev.IndustrialRevolutionClient
import me.steven.indrev.api.machines.Tier
import me.steven.indrev.networks.EndpointData
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.client.node.ClientServoNodeInfo
import me.steven.indrev.networks.client.node.to
import me.steven.indrev.utils.blockSpriteId
import me.steven.indrev.utils.identifier
import com.mojang.math.Quadrant
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter
import net.minecraft.client.renderer.block.BlockAndTintGetter
import net.minecraft.client.resources.model.ModelBaker
import net.minecraft.resources.Identifier
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.RandomSource
import net.minecraft.world.level.block.state.BlockState
import java.util.function.Predicate

class ItemPipeBlockStateModel(tier: Tier) : BasePipeBlockStateModel(tier, "item_pipe") {
    override val spriteIdCollection = mutableListOf(
        blockSpriteId("block/item_pipe_center_${tier.toString().lowercase()}"),
        blockSpriteId("block/item_pipe_side_${tier.toString().lowercase()}"),
        blockSpriteId("block/servo_retriever"),
        blockSpriteId("block/servo_output")
    )

    val retrieverServoMeshes = arrayOfNulls<Mesh>(6)
    val outputServoMeshes = arrayOfNulls<Mesh>(6)

    override fun bake(loader: ModelBaker) {
        super.bake(loader)

        bakeServoMeshes(retrieverServoMeshes, loader, identifier("block/servo_retriever_item"))
        bakeServoMeshes(outputServoMeshes, loader, identifier("block/servo_output_item"))
    }

    private fun bakeServoMeshes(target: Array<Mesh?>, loader: ModelBaker, modelId: Identifier) {
        target[0] = buildDefaultMesh(0, loader, modelId, rotationOf(Quadrant.R270, Quadrant.R0)) // NORTH
        target[1] = buildDefaultMesh(1, loader, modelId, rotationOf(Quadrant.R270, Quadrant.R90)) // EAST
        target[2] = buildDefaultMesh(2, loader, modelId, rotationOf(Quadrant.R270, Quadrant.R180)) // SOUTH
        target[3] = buildDefaultMesh(3, loader, modelId, rotationOf(Quadrant.R270, Quadrant.R270)) // WEST
        target[4] = buildDefaultMesh(4, loader, modelId, rotationOf(Quadrant.R180, Quadrant.R0)) // UP
        target[5] = buildDefaultMesh(5, loader, modelId, rotationOf(Quadrant.R0, Quadrant.R0)) // DOWN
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
        IndustrialRevolutionClient.CLIENT_NETWORK_STATE[Network.Type.ITEM]?.get(pos)?.to<ClientServoNodeInfo>()?.servos?.forEach { (dir, type) ->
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
