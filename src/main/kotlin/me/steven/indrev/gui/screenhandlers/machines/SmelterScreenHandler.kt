package me.steven.indrev.gui.screenhandlers.machines

import io.github.cottonmc.cotton.gui.widget.WGridPanel
import io.github.cottonmc.cotton.gui.widget.WItemSlot
import me.steven.indrev.blockentities.crafters.SmelterBlockEntity
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.gui.screenhandlers.SMELTER_HANDLER
import me.steven.indrev.gui.widgets.machines.fluidTank
import me.steven.indrev.gui.widgets.machines.processBar
import me.steven.indrev.gui.add
import me.steven.indrev.gui.configure
import me.steven.indrev.utils.identifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ContainerLevelAccess

class SmelterScreenHandler(syncId: Int, playerInventory: Inventory, ctx: ContainerLevelAccess) :
    IRGuiScreenHandler(
        SMELTER_HANDLER,
        syncId,
        playerInventory,
        ctx
    ) {
    init {
        val root = WGridPanel()
        setRootPanel(root)
        configure("block.indrev.smelter", ctx, playerInventory, blockInventory!!)

        val inputSlot = WItemSlot.of(blockInventory!!, 2)
        root.add(inputSlot, 3.5, 1.8)

        withBlockEntity<SmelterBlockEntity> { be ->
            val processWidget = processBar(be, SmelterBlockEntity.CRAFTING_COMPONENT_ID)
            root.add(processWidget, 4.8, 1.8)

            val fluid = fluidTank(be, SmelterBlockEntity.TANK_ID)
            root.add(fluid, 6.2, 1.0)
        }

        root.validate(this)
    }

    override fun stillValid(player: Player): Boolean = true

    companion object {
        val SCREEN_ID = identifier("smelter")
    }
}