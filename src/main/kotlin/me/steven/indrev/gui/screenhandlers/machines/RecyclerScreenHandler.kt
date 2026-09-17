package me.steven.indrev.gui.screenhandlers.machines

import io.github.cottonmc.cotton.gui.widget.WGridPanel
import io.github.cottonmc.cotton.gui.widget.WItemSlot
import me.steven.indrev.blockentities.crafters.RecyclerBlockEntity
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.gui.screenhandlers.RECYCLER_HANDLER
import me.steven.indrev.gui.widgets.machines.processBar
import me.steven.indrev.gui.add
import me.steven.indrev.gui.configure
import me.steven.indrev.utils.identifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ContainerLevelAccess

class RecyclerScreenHandler(syncId: Int, playerInventory: Inventory, ctx: ContainerLevelAccess) :
    IRGuiScreenHandler(
        RECYCLER_HANDLER,
        syncId,
        playerInventory,
        ctx
    ) {
    init {
        val root = WGridPanel()
        setRootPanel(root)
        configure("block.indrev.recycler", ctx, playerInventory, blockInventory!!)

        val inputSlot = WItemSlot.of(blockInventory!!, 2)
        root.add(inputSlot, 2.8, 1.8)

        withBlockEntity<RecyclerBlockEntity> { be ->
            val processWidget = processBar(be, RecyclerBlockEntity.CRAFTING_COMPONENT_ID)
            root.add(processWidget, 3.95, 1.8)
        }

        val outputSlot = WItemSlot.outputOf(blockInventory!!, 3)
        outputSlot.isInsertingAllowed = false
        root.add(outputSlot, 5.44, 1.8)

        root.validate(this)
    }

    override fun stillValid(player: Player): Boolean = true

    companion object {
        val SCREEN_ID = identifier("recycler")
    }
}