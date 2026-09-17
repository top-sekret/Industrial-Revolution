package me.steven.indrev.networks.item

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2ObjectFunction
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.ServoNetworkState
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import java.util.function.LongFunction

class ItemNetworkState(world: ServerLevel) : ServoNetworkState<ItemNetwork>(Network.Type.ITEM, world) {

    val filters = Long2ObjectOpenHashMap<Object2ObjectOpenHashMap<Direction, ItemFilterData>>()
    private val recentlyRemovedFilters = Long2ObjectOpenHashMap<Object2ObjectOpenHashMap<Direction, ItemFilterData>>()

    override fun onRemoved(pos: BlockPos) {
        super.onRemoved(pos)
        if (filters.containsKey(pos.asLong()))
            recentlyRemovedFilters[pos.asLong()] = filters.remove(pos.asLong())
    }

    override fun onSet(blockPos: BlockPos, network: ItemNetwork) {
        super.onSet(blockPos, network)
        if (recentlyRemovedFilters.containsKey(blockPos.asLong())) {
            filters[blockPos.asLong()] = recentlyRemovedFilters.remove(blockPos.asLong())
        }
    }

    override fun clearCachedData(importCache: Boolean) {
        super.clearCachedData(importCache)
        if (importCache) {
            recentlyRemovedFilters.forEach { e -> filters[e.key] = e.value }
        }
        recentlyRemovedFilters.clear()
    }

    fun getFilterData(pos: BlockPos, direction: Direction, createIfAbsent: Boolean = false): ItemFilterData {
        return if (createIfAbsent)
            filters.computeIfAbsent(pos.asLong(), LongFunction { Object2ObjectOpenHashMap() }).computeIfAbsent(direction, Object2ObjectFunction { ItemFilterData() })
        else
            filters.get(pos.asLong())?.get(direction) ?: ItemFilterData.ACCEPTING_FILTER_DATA
    }

    override fun save(tag: CompoundTag): CompoundTag {
        val filtersTag = ListTag()
        filters.forEach { (pos, modes) ->
            val sidesTag = ListTag()
            modes.forEach { (dir, filterData) ->
                if (filterData != ItemFilterData.ACCEPTING_FILTER_DATA) {
                    val t = CompoundTag()
                    t.put(dir.ordinal.toString(), filterData.writeNbt(CompoundTag(), world.registryAccess()))
                    sidesTag.add(t)
                }
            }
            val posTag = CompoundTag()
            posTag.putLong("pos", pos)
            posTag.put("sides", sidesTag)
            filtersTag.add(posTag)

        }
        tag.put("filters", filtersTag)
        return super.save(tag)
    }

    companion object {
        fun readNbt(tag: CompoundTag, supplier: () -> ItemNetworkState): ItemNetworkState {
            val state = supplier()
            val modesTag = tag.getList("filters").orElseGet { ListTag() }
            for (posTag in modesTag) {
                val posTag = posTag as CompoundTag
                val pos = posTag.getLong("pos").orElse(0L)
                val map = Object2ObjectOpenHashMap<Direction, ItemFilterData>()
                val sidesTag = posTag.getList("sides").orElseGet { ListTag() }
                for (t in sidesTag) {
                    val sideTag = t as CompoundTag
                    for (id in sideTag.keySet()) {
                        val data = ItemFilterData().readNbt(sideTag.getCompoundOrEmpty(id), state.world.registryAccess())
                        val dir = Direction.entries[id.toInt()]
                        map[dir] = data
                    }
                }

                state.filters[pos] = map
            }

            ServoNetworkState.readNbt(tag) { state }

            return state

        }
    }


}