package me.steven.indrev.networks

import it.unimi.dsi.fastutil.longs.LongOpenHashSet
import it.unimi.dsi.fastutil.objects.Object2ObjectFunction
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet
import me.steven.indrev.networks.client.ClientNetworkInfo
import me.steven.indrev.networks.client.ClientServoNetworkInfo
import me.steven.indrev.networks.client.node.ClientServoNodeInfo
import me.steven.indrev.networks.energy.EnergyNetwork
import me.steven.indrev.networks.factory.ENERGY_NET_FACTORY
import me.steven.indrev.networks.factory.FLUID_NET_FACTORY
import me.steven.indrev.networks.factory.ITEM_NET_FACTORY
import me.steven.indrev.networks.factory.NetworkFactory
import me.steven.indrev.networks.fluid.FluidNetwork
import me.steven.indrev.networks.fluid.FluidNetworkState
import me.steven.indrev.networks.item.ItemNetwork
import me.steven.indrev.networks.item.ItemNetworkState
import me.steven.indrev.utils.energyNetworkState
import me.steven.indrev.utils.fluidNetworkState
import me.steven.indrev.utils.itemNetworkState
import net.minecraft.world.level.block.Block
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import java.util.*

abstract class Network(
    val type: Type<*>,
    val world: ServerLevel,
    val pipes: MutableSet<BlockPos> = ObjectOpenHashSet(),
    val containers: MutableMap<BlockPos, EnumSet<Direction>> = Object2ObjectOpenHashMap()
) {

    val state = type.getNetworkState(world)

    protected val queue = Object2ObjectOpenHashMap<BlockPos, MutableList<Node>>(containers.size)

    protected fun isQueueValid(): Boolean {
        if (queue.isEmpty() && containers.isNotEmpty()) {
            buildQueue()
        }
        return queue.isNotEmpty()
    }

    protected fun buildQueue() {
        queue.clear()
        containers.forEach { (pos, _) ->
            find(pos, pos, 0, LongOpenHashSet())
        }
    }

    protected fun find(source: BlockPos, blockPos: BlockPos, count: Int, s: LongOpenHashSet) {
        DIRECTIONS.forEach { dir ->
            val offset = blockPos.relative(dir.opposite)
            if (pipes.contains(offset) && s.add(offset.asLong())) {
                find(source, offset, count + 1, s)
            }
            if (source != offset && containers.contains(offset) && containers[offset]!!.contains(dir)) {
                queue.computeIfAbsent(source, Object2ObjectFunction { ArrayList(containers.size) }).add(Node(source, offset, count, dir))
            }
        }
    }

    abstract fun tick(world: ServerLevel)

    open fun remove() {
        state.remove(this)
    }

    @Suppress("UNCHECKED_CAST")
    open fun appendPipe(block: Block, blockPos: BlockPos) {
        pipes.add(blockPos)

        state[blockPos] = this
    }

    open fun appendContainer(blockPos: BlockPos, direction: Direction) {
        containers.computeIfAbsent(blockPos) { EnumSet.noneOf(Direction::class.java) }.add(direction)
        state[blockPos] = this
    }

    companion object {

        val DIRECTIONS = Direction.values()

        fun <T : Network> handleBreak(state: NetworkState<T>, pos: BlockPos) {
            state.networksByPos[pos.asLong()]?.remove()
            DIRECTIONS.forEach {
                val offset = pos.relative(it)
                handleUpdate(state, offset)
            }
        }

        fun <T : Network> handleUpdate(state: NetworkState<T>, pos: BlockPos) {
            state.networksByPos[pos.asLong()]?.remove()
            state.queueUpdate(pos.asLong(), true)
        }
    }
    abstract class Type<T : Network>(val key: String) {

        abstract val factory: NetworkFactory<T>

        abstract fun createEmpty(world: ServerLevel): T

        abstract fun getNetworkState(world: ServerLevel): NetworkState<T>

        open fun createClientNetworkInfo(world: ServerLevel): ClientNetworkInfo<*>? {
            val state = getNetworkState(world)
            if (state !is ServoNetworkState<*>) return null
            return ClientServoNetworkInfo().also {
                state.endpointData.forEach { (pos, data) ->
                    val info = ClientServoNodeInfo(pos, Object2ObjectOpenHashMap())
                    data.forEach { (dir, endpointData) ->
                        info.servos[dir] = endpointData.type
                    }
                    it.pipes[pos] = info
                }
            }
        }

        companion object {
            val ENERGY = object : Type<EnergyNetwork>(NetworkState.ENERGY_KEY) {

                override val factory: NetworkFactory<EnergyNetwork> = ENERGY_NET_FACTORY

                override fun createEmpty(world: ServerLevel): EnergyNetwork = EnergyNetwork(world)

                override fun getNetworkState(world: ServerLevel): NetworkState<EnergyNetwork> = world.energyNetworkState
            }
            val FLUID = object : Type<FluidNetwork>(NetworkState.FLUID_KEY) {

                override val factory: NetworkFactory<FluidNetwork> = FLUID_NET_FACTORY

                override fun createEmpty(world: ServerLevel): FluidNetwork = FluidNetwork(world)

                override fun getNetworkState(world: ServerLevel): FluidNetworkState = world.fluidNetworkState
            }
            val ITEM = object : Type<ItemNetwork>(NetworkState.ITEM_KEY) {

                override val factory: NetworkFactory<ItemNetwork> = ITEM_NET_FACTORY

                override fun createEmpty(world: ServerLevel): ItemNetwork = ItemNetwork(world)

                override fun getNetworkState(world: ServerLevel): ItemNetworkState = world.itemNetworkState
            }

            fun valueOf(string: String): Type<*> {
                return when (string) {
                    NetworkState.ENERGY_KEY -> ENERGY
                    NetworkState.FLUID_KEY -> FLUID
                    NetworkState.ITEM_KEY -> ITEM
                    else -> throw IllegalArgumentException("Unknown network type $string")
                }
            }
        }
    }
}