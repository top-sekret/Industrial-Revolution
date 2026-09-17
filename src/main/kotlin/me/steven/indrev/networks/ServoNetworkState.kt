package me.steven.indrev.networks

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2ObjectFunction
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap
import me.steven.indrev.packets.client.SyncNetworkServosPacket
import io.netty.buffer.Unpooled
import net.minecraft.network.FriendlyByteBuf
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.world.entity.player.Player
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import java.util.*
import java.util.function.LongFunction

abstract class ServoNetworkState<T : Network>(type: Network.Type<T>, world: ServerLevel) : NetworkState<T>(type, world) {
    val endpointData = Long2ObjectOpenHashMap<Object2ObjectOpenHashMap<Direction, EndpointData>>()
    private val recentlyRemoved = Long2ObjectOpenHashMap<Object2ObjectOpenHashMap<Direction, EndpointData>>()

    private val syncedMaps = Object2IntOpenHashMap<UUID>()

    init {
        syncedMaps.defaultReturnValue(-1)
    }

    var version = 1

    override fun tick(world: ServerLevel) {
        super.tick(world)

        sync(world)
        clearCachedData(false)
    }

    fun sync(world: ServerLevel) {
        world.players().forEach { player ->
            val v = syncedMaps.getInt(player.uuid)
            if (version > v) {
                val buf = FriendlyByteBuf(Unpooled.buffer())
                type.createClientNetworkInfo(world)?.write(buf)
                ServerPlayNetworking.send(player, SyncNetworkServosPacket.Payload(type, buf.array().copyOfRange(buf.readerIndex(), buf.writerIndex())))
                syncedMaps[player.uuid] =version
            }
        }
    }

    fun onDimChange(playerEntity: Player) {
        syncedMaps.removeInt(playerEntity.uuid)
    }

    override fun onRemoved(pos: BlockPos) {
        version++
        super.onRemoved(pos)
        if (endpointData.containsKey(pos.asLong()))
            recentlyRemoved[pos.asLong()] = endpointData.remove(pos.asLong())
    }

    override fun onSet(blockPos: BlockPos, network: T) {
        version++
        if (recentlyRemoved.containsKey(blockPos.asLong())) {
            endpointData[blockPos.asLong()] = recentlyRemoved.remove(blockPos.asLong())
        }
    }

    fun hasServo(blockPos: BlockPos, direction: Direction): Boolean {
        return endpointData.get(blockPos.asLong())?.get(direction)?.type?.let { it != EndpointData.Type.INPUT } == true
    }

    fun getEndpointData(pos: BlockPos, direction: Direction, createIfAbsent: Boolean = false): EndpointData? {
        return getEndpointData(pos.asLong(), direction, createIfAbsent)
    }

    fun getEndpointData(pos: Long, direction: Direction, createIfAbsent: Boolean = false): EndpointData? {
        return if (createIfAbsent)
            endpointData.computeIfAbsent(pos, LongFunction { Object2ObjectOpenHashMap() })
                .computeIfAbsent(direction, Object2ObjectFunction { EndpointData(EndpointData.Type.INPUT, null) })
        else
            endpointData.get(pos)?.get(direction)
    }

    fun removeEndpointData(pos: BlockPos, direction: Direction): EndpointData? {
        version++
        val datas = endpointData.get(pos.asLong()) ?: return null
        val d = datas.remove(direction)
        if (datas.isEmpty()) endpointData.remove(pos.asLong())
        return d
    }

    open fun clearCachedData(importCache: Boolean) {
        if (importCache) {
            recentlyRemoved.forEach { e -> endpointData[e.key] = e.value }
        }
        this.recentlyRemoved.clear()
    }

    override fun save(tag: CompoundTag): CompoundTag {
        val modesTag = ListTag()
        endpointData.forEach { (pos, modes) ->
            val sidesTag = ListTag()
            modes.forEach { (dir, mode) ->
                val t = CompoundTag()
                t.put(dir.ordinal.toString(), mode.writeNbt(CompoundTag()))
                sidesTag.add(t)
            }
            val posTag = CompoundTag()
            posTag.putLong("pos", pos)
            posTag.put("sides", sidesTag)
            modesTag.add(posTag)

        }
        tag.put("modes", modesTag)
        return super.save(tag)
    }

    companion object {
        fun <T : Network, P : ServoNetworkState<T>> readNbt(tag: CompoundTag, supplier: () -> P): P {
            val state = supplier()
            val modesTag = tag.getList("modes").orElseGet { ListTag() }
            for (posTag in modesTag) {
                val posTag = posTag as CompoundTag
                val pos = posTag.getLong("pos").orElse(0L)
                val map = Object2ObjectOpenHashMap<Direction, EndpointData>()
                val sidesTag = posTag.getList("sides").orElseGet { ListTag() }
                for (t in sidesTag) {
                    val sideTag = t as CompoundTag
                    for (id in sideTag.keySet()) {
                        val data = EndpointData(EndpointData.Type.INPUT, EndpointData.Mode.NEAREST_FIRST).readNbt(sideTag.getCompoundOrEmpty(id))
                        val dir = Direction.entries[id.toInt()]
                        map[dir] = data
                    }
                }

                state.endpointData[pos] = map
            }

            return state
        }
    }
}