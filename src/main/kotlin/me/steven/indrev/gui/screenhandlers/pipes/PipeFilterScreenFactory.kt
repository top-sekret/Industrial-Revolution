package me.steven.indrev.gui.screenhandlers.pipes

import me.steven.indrev.networks.EndpointData
import me.steven.indrev.networks.Network
import me.steven.indrev.networks.item.ItemNetworkState
import me.steven.indrev.utils.literal
import net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.level.ServerLevel
import net.minecraft.network.chat.Component
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.item.ItemStack

data class PipeFilterScreenData(
    val dir: Direction,
    val pos: BlockPos,
    val filter: List<ItemStack>,
    val whitelist: Boolean,
    val matchDurability: Boolean,
    val matchTag: Boolean,
    val type: EndpointData.Type?,
    val mode: EndpointData.Mode?
)

val PIPE_FILTER_SCREEN_DATA_CODEC: StreamCodec<RegistryFriendlyByteBuf, PipeFilterScreenData> = StreamCodec.of(
    { buf, data ->
        Direction.STREAM_CODEC.encode(buf, data.dir)
        BlockPos.STREAM_CODEC.encode(buf, data.pos)
        buf.writeInt(data.filter.size)
        data.filter.forEach { ItemStack.STREAM_CODEC.encode(buf, it) }
        buf.writeBoolean(data.whitelist)
        buf.writeBoolean(data.matchDurability)
        buf.writeBoolean(data.matchTag)
        buf.writeBoolean(data.type != null)
        data.type?.let { buf.writeEnum(it) }
        buf.writeBoolean(data.mode != null)
        data.mode?.let { buf.writeEnum(it) }
    },
    { buf ->
        val dir = Direction.STREAM_CODEC.decode(buf)
        val pos = BlockPos.STREAM_CODEC.decode(buf)
        val size = buf.readInt()
        val filter = (0 until size).map { ItemStack.STREAM_CODEC.decode(buf) }
        val whitelist = buf.readBoolean()
        val matchDurability = buf.readBoolean()
        val matchTag = buf.readBoolean()
        val type = if (buf.readBoolean()) buf.readEnum(EndpointData.Type::class.java) else null
        val mode = if (buf.readBoolean()) buf.readEnum(EndpointData.Mode::class.java) else null
        PipeFilterScreenData(dir, pos, filter, whitelist, matchDurability, matchTag, type, mode)
    }
)

class PipeFilterScreenFactory(
    private val handlerFactory: (Int, Inventory) -> AbstractContainerMenu,
    private val pos: BlockPos,
    private val dir: Direction
) : ExtendedMenuProvider<PipeFilterScreenData> {
    override fun createMenu(syncId: Int, inv: Inventory, player: Player): AbstractContainerMenu {
        return handlerFactory(syncId, inv!!)
    }

    override fun getScreenOpeningData(player: ServerPlayer): PipeFilterScreenData {
        val state = Network.Type.ITEM.getNetworkState(player.level() as ServerLevel) as? ItemNetworkState
        val data = state?.getEndpointData(pos, dir, false)
        val filterData = state?.getFilterData(pos, dir, true)
        return PipeFilterScreenData(
            dir,
            pos,
            filterData?.filter?.toList() ?: emptyList(),
            filterData?.whitelist ?: false,
            filterData?.matchDurability ?: false,
            filterData?.matchTag ?: false,
            data?.type,
            data?.mode
        )
    }

    override fun getDisplayName(): Component = literal("Item Filter")
}
