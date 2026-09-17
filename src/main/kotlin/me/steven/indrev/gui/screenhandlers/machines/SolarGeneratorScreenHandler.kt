package me.steven.indrev.gui.screenhandlers.machines

import io.github.cottonmc.cotton.gui.widget.WGridPanel
import io.github.cottonmc.cotton.gui.widget.data.HorizontalAlignment
import me.steven.indrev.blockentities.generators.SolarGeneratorBlockEntity
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.gui.screenhandlers.SOLAR_GENERATOR_HANDLER
import me.steven.indrev.gui.widgets.misc.WDynamicSprite
import me.steven.indrev.gui.widgets.misc.WText
import me.steven.indrev.gui.add
import me.steven.indrev.gui.configure
import me.steven.indrev.utils.identifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ContainerLevelAccess
import me.steven.indrev.utils.translatable

class SolarGeneratorScreenHandler(
    syncId: Int,
    playerInventory: Inventory,
    ctx: ContainerLevelAccess
) :
    IRGuiScreenHandler(
        SOLAR_GENERATOR_HANDLER,
        syncId,
        playerInventory,
        ctx
    ) {
    init {
        val root = WGridPanel()
        setRootPanel(root)
        configure("block.indrev.solar_generator", ctx, playerInventory, blockInventory!!)

        ctx.execute { world, pos ->
            val blockEntity = world.getBlockEntity(pos) as? SolarGeneratorBlockEntity ?: return@execute
            val sprite = WDynamicSprite { if (blockEntity.shouldGenerate()) GENERATING_ICON else NOT_GENERATING_ICON }
            root.add(sprite, 4.5, 2.0)
            sprite.setSize(19, 10)

            val text = WText({
                if (blockEntity.shouldGenerate()) translatable("gui.indrev.solar.on")
                else translatable("gui.indrev.heatgen.idle")
            }, HorizontalAlignment.CENTER, 0x404040)
            root.add(text, 5.0, 2.7)
        }

        root.validate(this)
    }

    override fun stillValid(player: Player): Boolean = true

    companion object {
        val SCREEN_ID = identifier("solar_generator")
        private val GENERATING_ICON = identifier("textures/gui/sun_icon.png")
        private val NOT_GENERATING_ICON = identifier("textures/gui/sun_unlit_icon.png")
    }
}