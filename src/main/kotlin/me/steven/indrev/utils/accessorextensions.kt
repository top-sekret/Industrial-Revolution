package me.steven.indrev.utils

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap
import me.steven.indrev.api.ServerWorldExtension
import me.steven.indrev.networks.energy.EnergyNetworkState
import me.steven.indrev.networks.fluid.FluidNetworkState
import me.steven.indrev.networks.item.ItemNetworkState
import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache
import net.minecraft.server.level.ServerLevel
import net.minecraft.core.Direction
import team.reborn.energy.api.EnergyStorage

val ServerLevel.energyIoCache: Long2ObjectOpenHashMap<BlockApiCache<EnergyStorage, Direction?>>
    get() = (this as ServerWorldExtension).indrev_getEnergyCache()

val ServerLevel.energyNetworkState: EnergyNetworkState
    get() = (this as ServerWorldExtension).indrev_getEnergyNetworkState()

val ServerLevel.fluidNetworkState: FluidNetworkState
    get() = (this as ServerWorldExtension).indrev_getFluidNetworkState()

val ServerLevel.itemNetworkState: ItemNetworkState
    get() = (this as ServerWorldExtension).indrev_getItemNetworkState()