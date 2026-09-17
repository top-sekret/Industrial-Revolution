package me.steven.indrev.networks;

import com.mojang.serialization.Codec;
import me.steven.indrev.networks.energy.EnergyNetworkState;
import me.steven.indrev.networks.fluid.FluidNetworkState;
import me.steven.indrev.networks.item.ItemNetworkState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/**
 * Bridges the codec-based SavedDataType storage with the hand-rolled NBT
 * (de)serialization the network states already implement.
 */
public final class CodecHolder {
    private CodecHolder() {
    }

    public static Codec<EnergyNetworkState> energy(ServerLevel world) {
        return CompoundTag.CODEC.xmap(
                tag -> EnergyNetworkState.Companion.readNbt(tag, () -> new EnergyNetworkState(world)),
                state -> state.save(new CompoundTag()));
    }

    public static Codec<FluidNetworkState> fluid(ServerLevel world) {
        return CompoundTag.CODEC.xmap(
                tag -> ServoNetworkState.Companion.readNbt(tag, () -> new FluidNetworkState(world)),
                state -> state.save(new CompoundTag()));
    }

    public static Codec<ItemNetworkState> item(ServerLevel world) {
        return CompoundTag.CODEC.xmap(
                tag -> ItemNetworkState.Companion.readNbt(tag, () -> new ItemNetworkState(world)),
                state -> state.save(new CompoundTag()));
    }
}
