package me.steven.indrev.networks.energy

import me.steven.indrev.networks.Network
import me.steven.indrev.networks.NetworkState
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtUtils
import net.minecraft.nbt.ListTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.BlockPos

class EnergyNetworkState(world: ServerLevel) : NetworkState<EnergyNetwork>(Network.Type.ENERGY, world) {

    private var destroyedEnergy = 0L

    val savedEnergy = mutableMapOf<BlockPos, Long>()

    override fun add(network: Network) {
        super.add(network)

        if (network is EnergyNetwork) {
            network.energy += destroyedEnergy.coerceAtMost(network.capacity)
            destroyedEnergy -= network.energy

            if (destroyedEnergy <= 0) destroyedEnergy = 0
        }
    }

    override fun remove(network: Network) {
        super.remove(network)

        if (network is EnergyNetwork) {
            destroyedEnergy += network.energy
        }
    }

    override fun tick(world: ServerLevel) {
        super.tick(world)
        destroyedEnergy = 0
    }

    override fun save(tag: CompoundTag): CompoundTag {
        val list = ListTag()
        networks.forEach { network ->
            val pos = network.pipes.minByOrNull { it }  ?: return@forEach
            val networkTag = CompoundTag()
            networkTag.put("Pos", NbtUtils.writeBlockPos(pos))
            networkTag.putLong("Energy", (network as EnergyNetwork).energy)
            list.add(networkTag)
        }
        tag.put("SavedEnergy", list)
        return super.save(tag)
    }


    companion object {
        fun readNbt(tag: CompoundTag, supplier: () -> EnergyNetworkState): EnergyNetworkState {
            val state = supplier()
            val list = tag.getList("SavedEnergy", 10)

            list.forEach { t ->
                val networkTag = t as CompoundTag
                val pos = NbtUtils.readBlockPos(networkTag.getCompound("Pos"))
                val energy = networkTag.getLong("Energy")
                state.savedEnergy[pos] = energy
            }

            return state
        }
    }
}