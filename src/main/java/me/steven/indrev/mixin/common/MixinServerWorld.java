package me.steven.indrev.mixin.common;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import me.steven.indrev.api.ServerWorldExtension;
import me.steven.indrev.networks.CodecHolder;
import me.steven.indrev.networks.Network;
import me.steven.indrev.networks.NetworkState;
import me.steven.indrev.networks.ServoNetworkState;
import me.steven.indrev.networks.energy.EnergyNetwork;
import me.steven.indrev.networks.energy.EnergyNetworkState;
import me.steven.indrev.networks.fluid.FluidNetworkState;
import me.steven.indrev.networks.item.ItemNetworkState;
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import team.reborn.energy.api.EnergyStorage;

import java.util.function.Supplier;

@Mixin(ServerLevel.class)
public abstract class MixinServerWorld implements ServerWorldExtension {

    private final Long2ObjectOpenHashMap<BlockApiCache<EnergyStorage, Direction>> indrev_energyIoCache = new Long2ObjectOpenHashMap<>();

    private ItemNetworkState indrev_itemNetworkState = null;
    private FluidNetworkState indrev_fluidNetworkState = null;
    private EnergyNetworkState indrev_energyNetworkState = null;

    @Shadow
    public abstract SavedDataStorage getDataStorage();

    @NotNull
    @Override
    public Long2ObjectOpenHashMap<BlockApiCache<EnergyStorage, Direction>> indrev_getEnergyCache() {
        return indrev_energyIoCache;
    }

    @NotNull
    @Override
    public EnergyNetworkState indrev_getEnergyNetworkState() {
        ServerLevel world = (ServerLevel) (Object) this;
        if (indrev_energyNetworkState == null) {
            indrev_energyNetworkState = getDataStorage().computeIfAbsent(energyDataType(world));
        }
        return indrev_energyNetworkState;
    }

    @NotNull
    @Override
    public FluidNetworkState indrev_getFluidNetworkState() {
        ServerLevel world = (ServerLevel) (Object) this;
        if (indrev_fluidNetworkState == null) {
            indrev_fluidNetworkState = getDataStorage().computeIfAbsent(fluidDataType(world));
        }
        return indrev_fluidNetworkState;
    }

    @NotNull
    @Override
    public ItemNetworkState indrev_getItemNetworkState() {
        ServerLevel world = (ServerLevel) (Object) this;
        if (indrev_itemNetworkState == null) {
            indrev_itemNetworkState = getDataStorage().computeIfAbsent(itemDataType(world));
        }
        return indrev_itemNetworkState;
    }

    private SavedDataType<EnergyNetworkState> energyDataType(ServerLevel world) {
        return new SavedDataType<>(
                Identifier.parse(Network.Type.Companion.getENERGY().getKey()),
                (Supplier<EnergyNetworkState>) () -> new EnergyNetworkState(world),
                CodecHolder.energy(world),
                DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    }

    private SavedDataType<FluidNetworkState> fluidDataType(ServerLevel world) {
        return new SavedDataType<>(
                Identifier.parse(Network.Type.Companion.getFLUID().getKey()),
                (Supplier<FluidNetworkState>) () -> new FluidNetworkState(world),
                CodecHolder.fluid(world),
                DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    }

    private SavedDataType<ItemNetworkState> itemDataType(ServerLevel world) {
        return new SavedDataType<>(
                Identifier.parse(Network.Type.Companion.getITEM().getKey()),
                (Supplier<ItemNetworkState>) () -> new ItemNetworkState(world),
                CodecHolder.item(world),
                DataFixTypes.SAVED_DATA_COMMAND_STORAGE);
    }
}
