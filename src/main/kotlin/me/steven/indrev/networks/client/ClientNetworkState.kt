package me.steven.indrev.networks.client

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.client.node.ClientNodeInfo
import me.steven.indrev.utils.component1
import me.steven.indrev.utils.component2
import me.steven.indrev.utils.component3
import net.minecraft.client.Minecraft
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.core.BlockPos

class ClientNetworkState<T : Network>(val type: Network.Type<T>) {

    private val nodes = Long2ObjectOpenHashMap<ClientNodeInfo>()

    fun processPacket(buf: FriendlyByteBuf, client: Minecraft) {

        val positions = hashSetOf<BlockPos>()

        val info = ClientServoNetworkInfo()
        info.read(buf)

        info.pipes.forEach { (pos, info) ->
            val oldInfo = nodes[pos]
            if (info != oldInfo) {
                positions.add(BlockPos.of(pos))
            }
        }
        client.execute {

            val before = nodes.clone()

            nodes.clear()
            nodes.putAll(info.pipes)

            positions.forEach { (x, y, z) ->
                Minecraft.getInstance().level?.setSectionDirtyWithNeighbors(x shr 4, y shr 4, z shr 4)
            }

            before.filterKeys { !positions.contains(BlockPos.of(it)) }.forEach {
                val (x, y, z) = BlockPos.of(it.key)
                Minecraft.getInstance().level?.setSectionDirtyWithNeighbors(x shr 4, y shr 4, z shr 4)
            }

        }
    }

    fun get(pos: BlockPos): ClientNodeInfo? = nodes[pos.asLong()]

    fun clear() {
        nodes.clear()
    }

    fun add(info: ClientNetworkInfo<*>) {
        info.createNodes().forEach { nodes[it.pos] = it }
    }
}