package me.steven.indrev.gui.screenhandlers.pipes

import me.steven.indrev.networks.Network
import me.steven.indrev.networks.item.ItemNetworkState
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.player.Inventory
import net.minecraft.network.FriendlyByteBuf
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.server.level.ServerPlayer
import net.minecraft.server.level.ServerLevel
import me.steven.indrev.utils.literal
import net.minecraft.network.chat.Component
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction

class PipeFilterScreenFactory(
    private val handlerFactory: (Int, Inventory) -> AbstractContainerMenu,
    private val pos: BlockPos,
    private val dir: Direction
) : ExtendedScreenHandlerFactory {
    override fun createMenu(syncId: Int, inv: Inventory?, player: Player?): AbstractContainerMenu {
        return handlerFactory(syncId, inv!!)
    }

    override fun writeScreenOpeningData(player: ServerPlayer, buf: FriendlyByteBuf) {
        (Network.Type.ITEM.getNetworkState(player.level() as ServerLevel) as? ItemNetworkState)?.let { state ->
            val data = state.getEndpointData(pos, dir, false)
            val filterData = state.getFilterData(pos, dir, true)
            buf.writeEnum(dir)
            buf.writeBlockPos(pos)
            filterData.filter.forEach { buf.writeItem(it) }
            buf.writeBoolean(filterData.whitelist)
            buf.writeBoolean(filterData.matchDurability)
            buf.writeBoolean(filterData.matchTag)
            buf.writeBoolean(data != null)
            if (data != null) {
                buf.writeEnum(data.type)
                buf.writeEnum(data.mode)
            }
        }
    }

    override fun getDisplayName(): Component = literal("Item Filter")

}