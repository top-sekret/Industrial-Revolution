package me.steven.indrev.networks.factory

import it.unimi.dsi.fastutil.longs.LongOpenHashSet
import me.steven.indrev.blockentities.cables.BasePipeBlockEntity
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.NetworkState
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.chunk.ChunkAccess

interface NetworkFactory<T : Network> {

    fun process(
        network: T,
        state: NetworkState<T>,
        world: ServerLevel,
        pos: BlockPos,
        direction: Direction,
        blockState: () -> BlockState
    ): Boolean

    fun deepScan(
        scanned: LongOpenHashSet,
        type: Network.Type<T>,
        state: NetworkState<T>,
        network: T,
        chunk: ChunkAccess,
        world: ServerLevel,
        blockPos: BlockPos,
        source: BlockPos,
        direction: Direction
    ) {
        val blockState by lazy { chunk.getBlockState(blockPos) }
        val shouldContinue = process(network, state, world, blockPos, direction) { blockState }
        val longPos = blockPos.asLong()
        if (blockPos != source && !scanned.add(longPos)) return
        if (shouldContinue) {
            if (state.networksByPos.containsKey(longPos)) {
                val oldNetwork = state.networksByPos[longPos]
                if (oldNetwork != network)
                    oldNetwork?.remove()
            }
            state.updatedPositions.add(longPos)
            val blockEntity = chunk.getBlockEntity(blockPos) as? BasePipeBlockEntity ?: return
            DIRECTIONS.forEach { dir ->
                if (blockEntity.connections[dir]!!.isConnected()) {
                    val nPos = blockPos.relative(dir)
                    if (nPos.x shr 4 == chunk.pos.x && nPos.z shr 4 == chunk.pos.z)
                        deepScan(scanned, type, state, network, chunk, world, nPos, source, dir)
                    else
                        deepScan(scanned, type, state, network, world.getChunk(nPos), world, nPos, source, dir)
                }
            }
        }
    }

    fun deepScan(
        type: Network.Type<T>,
        world: ServerLevel,
        source: BlockPos
    ): T {
        val network = type.createEmpty(world)
        DIRECTIONS.forEach { direction ->
            deepScan(LongOpenHashSet(), type, type.getNetworkState(world), network, world.getChunk(source), world, source, source, direction)
        }
        return network
    }

    companion object {
        val DIRECTIONS = Direction.values()
    }
}