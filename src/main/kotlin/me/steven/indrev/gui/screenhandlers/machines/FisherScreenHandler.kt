package me.steven.indrev.gui.screenhandlers.machines

import io.github.cottonmc.cotton.gui.widget.WGridPanel
import io.github.cottonmc.cotton.gui.widget.WItemSlot
import me.steven.indrev.gui.screenhandlers.FISHER_HANDLER
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.gui.widgets.misc.WTooltipedItemSlot
import me.steven.indrev.gui.add
import me.steven.indrev.gui.configure
import me.steven.indrev.utils.identifier
import me.steven.indrev.gui.setIcon
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ContainerLevelAccess
import me.steven.indrev.utils.translatable

class FisherScreenHandler(syncId: Int, playerInventory: Inventory, ctx: ContainerLevelAccess) :
    IRGuiScreenHandler(
        FISHER_HANDLER,
        syncId,
        playerInventory,
        ctx
    ) {
    init {
        val root = WGridPanel()
        setRootPanel(root)
        configure("block.indrev.fisher", ctx, playerInventory, blockInventory!!)

        root.add(WItemSlot.of(blockInventory!!, 2, 2, 2), 3.7, 0.7)

        val fishingRodSlot = WTooltipedItemSlot.of(blockInventory!!, 1, translatable("gui.indrev.fishingrod"))
        fishingRodSlot.setIcon(ctx, blockInventory!!, 1, FISHING_ROD_ICON)
        root.add(fishingRodSlot, 4.2, 3.0)

        root.validate(this)
    }

    companion object {
        val SCREEN_ID = identifier("fishing_farm_screen")
        val FISHING_ROD_ICON = identifier("textures/gui/fishing_rod_icon.png")
    }
}