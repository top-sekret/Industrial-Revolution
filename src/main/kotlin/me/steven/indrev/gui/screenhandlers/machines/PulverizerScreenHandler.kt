package me.steven.indrev.gui.screenhandlers.machines

import io.github.cottonmc.cotton.gui.widget.WGridPanel
import io.github.cottonmc.cotton.gui.widget.WItemSlot
import me.steven.indrev.blockentities.crafters.PulverizerBlockEntity
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.gui.screenhandlers.PULVERIZER_HANDLER
import me.steven.indrev.gui.widgets.machines.WCustomBar
import me.steven.indrev.gui.widgets.machines.processBar
import me.steven.indrev.gui.add
import me.steven.indrev.gui.configure
import me.steven.indrev.utils.identifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ContainerLevelAccess

class PulverizerScreenHandler(syncId: Int, playerInventory: Inventory, ctx: ContainerLevelAccess) :
    IRGuiScreenHandler(
        PULVERIZER_HANDLER,
        syncId,
        playerInventory,
        ctx
    ) {
    init {
        val root = WGridPanel()
        setRootPanel(root)
        configure("block.indrev.pulverizer", ctx, playerInventory, blockInventory!!)

        val inputSlot = WItemSlot.of(blockInventory!!, 2)
        root.add(inputSlot, 3.3, 1.2)

        val processWidget = query<PulverizerBlockEntity, WCustomBar> { be -> processBar(be, PulverizerBlockEntity.CRAFTING_COMPONENT_ID) }
        root.add(processWidget, 4.4, 1.2)

        val outputSlot = WItemSlot.outputOf(blockInventory!!, 3)
        outputSlot.isInsertingAllowed = false
        root.add(outputSlot, 5.84, 1.2)

        val extraOutputSlot = WItemSlot.of(blockInventory!!, 4)
        extraOutputSlot.isInsertingAllowed = false
        root.add(extraOutputSlot, 5.84, 2.5)

        root.validate(this)
    }

    override fun stillValid(player: Player): Boolean = true

    companion object {
        val SCREEN_ID = identifier("pulverizer_screen")
    }
}