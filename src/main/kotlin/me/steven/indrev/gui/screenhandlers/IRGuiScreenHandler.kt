package me.steven.indrev.gui.screenhandlers

import io.github.cottonmc.cotton.gui.SyncedGuiDescription
import io.github.cottonmc.cotton.gui.client.BackgroundPainter
import io.netty.buffer.Unpooled
import me.steven.indrev.blockentities.BaseBlockEntity
import me.steven.indrev.components.GuiSyncableComponent
import me.steven.indrev.gui.properties.SyncableProperty
import me.steven.indrev.packets.client.GuiPropertySyncPacket
import net.fabricmc.api.EnvType
import net.fabricmc.api.Environment
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.core.BlockPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.entity.player.Inventory
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.world.inventory.ContainerLevelAccess
import net.minecraft.world.inventory.MenuType
import net.minecraft.server.level.ServerPlayer
import net.minecraft.resources.Identifier
import java.util.Optional
import java.util.function.BiFunction

open class IRGuiScreenHandler(
    type: MenuType<*>,
    syncId: Int,
    playerInventory: Inventory,
    val ctx: ContainerLevelAccess
) : SyncedGuiDescription(type, syncId, playerInventory, getBlockInventory(ctx), getBlockPropertyDelegate(ctx)) {

    var component: GuiSyncableComponent? = null

    init {
        ctx.execute { world, pos ->
            val blockEntity = world.getBlockEntity(pos) as? BaseBlockEntity ?: return@execute
            component = blockEntity.guiSyncableComponent
        }

    }

    @Environment(EnvType.CLIENT)
    override fun addPainters() {
        super.addPainters()
        val offset = 170 - rootPanel.width
        rootPanel.backgroundPainter =
            BackgroundPainter.createLightDarkVariants(
                BackgroundPainter.createNinePatch(Identifier.fromNamespaceAndPath("libgui", "textures/gui/sprites/widget/panel_light.png")).setPadding(8)
                    .setRightPadding(offset),
                BackgroundPainter.createNinePatch(Identifier.fromNamespaceAndPath("libgui", "textures/gui/sprites/widget/panel_dark.png")).setPadding(8)
                    .setRightPadding(offset)
            )
    }


    @Suppress("UNCHECKED_CAST")
    inline fun <T : BlockEntity> withBlockEntity(block: (T) -> Unit) {
        val be = ctx.evaluate(BiFunction<Level, BlockPos, Optional<BlockEntity>> { world, pos ->
            Optional.ofNullable(world.getBlockEntity(pos))
        }).orElse(Optional.empty()).orElse(null) as? T
        if (be != null) block(be)
    }

    @Suppress("UNCHECKED_CAST")
    inline fun <T : BlockEntity, U> query(block: (T) -> U): U {
        val be = ctx.evaluate(BiFunction<Level, BlockPos, Optional<BlockEntity>> { world, pos ->
            Optional.ofNullable(world.getBlockEntity(pos))
        }).orElse(Optional.empty()).orElse(null) as? T
        return block(be ?: error("burh"))
    }

    fun syncProperties() {
        val props = component?.properties ?: return
        val player = playerInventory.player
        if (player is ServerPlayer) {
            for (i in props.indices) {
                if (props[i].isDirty) {
                    val buf = RegistryFriendlyByteBuf(Unpooled.buffer(), player.registryAccess())
                    props[i].toPacket(buf)
                    ServerPlayNetworking.send(player, GuiPropertySyncPacket.SyncPayload(containerId, i, buf.array().copyOfRange(buf.readerIndex(), buf.writerIndex())))
                    props[i].isDirty = false

                    onSyncedProperty(i, props[i])
                }
            }
        }
    }

    open fun onSyncedProperty(index: Int, property: SyncableProperty<*>) {

    }
}