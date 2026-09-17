package me.steven.indrev.gui

import me.steven.indrev.api.sideconfigs.ConfigurationType
import me.steven.indrev.api.sideconfigs.SideConfiguration
import me.steven.indrev.blockentities.MachineBlockEntity
import me.steven.indrev.utils.literal
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.server.level.ServerPlayer
import net.minecraft.core.BlockPos

data class ScrewdriverScreenData(
    val pos: BlockPos,
    val itemConfigured: Boolean,
    val itemConfig: SideConfiguration,
    val fluidConfigured: Boolean,
    val fluidConfig: SideConfiguration,
    val energyConfigured: Boolean,
    val energyConfig: SideConfiguration
)

fun sideConfigurationCodec(type: ConfigurationType): StreamCodec<RegistryFriendlyByteBuf, SideConfiguration> = StreamCodec.of(
    { buf, config -> config.writeBuf(buf) },
    { buf -> SideConfiguration(type).apply { readBuf(buf) } }
)

val SCREWDRIVER_SCREEN_DATA_CODEC: StreamCodec<RegistryFriendlyByteBuf, ScrewdriverScreenData> = StreamCodec.composite(
    BlockPos.STREAM_CODEC, ScrewdriverScreenData::pos,
    ByteBufCodecs.BOOL, ScrewdriverScreenData::itemConfigured,
    sideConfigurationCodec(ConfigurationType.ITEM), ScrewdriverScreenData::itemConfig,
    ByteBufCodecs.BOOL, ScrewdriverScreenData::fluidConfigured,
    sideConfigurationCodec(ConfigurationType.FLUID), ScrewdriverScreenData::fluidConfig,
    ByteBufCodecs.BOOL, ScrewdriverScreenData::energyConfigured,
    sideConfigurationCodec(ConfigurationType.ENERGY), ScrewdriverScreenData::energyConfig
) { pos, itemConfigured, itemConfig, fluidConfigured, fluidConfig, energyConfigured, energyConfig ->
    ScrewdriverScreenData(pos, itemConfigured, itemConfig, fluidConfigured, fluidConfig, energyConfigured, energyConfig)
}

class ScrewdriverScreenHandlerFactory(
    private val handlerFactory: (Int, Inventory, ContainerLevelAccess) -> AbstractContainerMenu,
    private val pos: BlockPos,
    val blockEntity: MachineBlockEntity<*>
) : ExtendedMenuProvider<ScrewdriverScreenData> {
    override fun createMenu(syncId: Int, inv: Inventory, player: Player): AbstractContainerMenu {
        return handlerFactory(syncId, inv!!, ContainerLevelAccess.create(inv.player.level(), pos))
    }

    override fun getScreenOpeningData(player: ServerPlayer): ScrewdriverScreenData = ScrewdriverScreenData(
        pos,
        blockEntity.isConfigurable(ConfigurationType.ITEM),
        if (blockEntity.isConfigurable(ConfigurationType.ITEM)) blockEntity.getCurrentConfiguration(ConfigurationType.ITEM) else SideConfiguration.EMPTY_ITEM,
        blockEntity.isConfigurable(ConfigurationType.FLUID),
        if (blockEntity.isConfigurable(ConfigurationType.FLUID)) blockEntity.getCurrentConfiguration(ConfigurationType.FLUID) else SideConfiguration.EMPTY_FLUID,
        blockEntity.isConfigurable(ConfigurationType.ENERGY),
        if (blockEntity.isConfigurable(ConfigurationType.ENERGY)) blockEntity.getCurrentConfiguration(ConfigurationType.ENERGY) else SideConfiguration.EMPTY_ENERGY
    )

    override fun getDisplayName(): Component = literal("test")
}
