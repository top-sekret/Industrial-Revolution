package me.steven.indrev.gui.screenhandlers.machines

import io.github.cottonmc.cotton.gui.widget.WGridPanel
import io.github.cottonmc.cotton.gui.widget.WItemSlot
import me.steven.indrev.blockentities.crafters.CraftingMachineBlockEntity
import me.steven.indrev.blockentities.crafters.ElectricFurnaceBlockEntity
import me.steven.indrev.gui.screenhandlers.ELECTRIC_FURNACE_HANDLER
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.gui.widgets.machines.WCustomBar
import me.steven.indrev.gui.widgets.machines.processBar
import me.steven.indrev.gui.add
import me.steven.indrev.gui.configure
import me.steven.indrev.utils.identifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ContainerLevelAccess

class ElectricFurnaceScreenHandler(
    syncId: Int,
    playerInventory: Inventory,
    ctx: ContainerLevelAccess
) :
    IRGuiScreenHandler(
        ELECTRIC_FURNACE_HANDLER,
        syncId,
        playerInventory,
        ctx
    ) {
    init {
        val root = WGridPanel()
        setRootPanel(root)
        configure("block.indrev.electric_furnace", ctx, playerInventory, blockInventory!!)

        val inputSlot = WItemSlot.of(blockInventory!!, 2)
        root.add(inputSlot, 3.3, 1.8)

        val processWidget = query<ElectricFurnaceBlockEntity, WCustomBar> { be -> processBar(be, ElectricFurnaceBlockEntity.CRAFTING_COMPONENT_ID) }
        root.add(processWidget, 4.45, 1.8)

        val outputSlot = WItemSlot.outputOf(blockInventory!!, 3)
        outputSlot.addChangeListener { _, _, _, _ ->
            val player = playerInventory.player
            if (!player.level().isClientSide) {
                ctx.execute { world, pos ->
                    val blockEntity = world.getBlockEntity(pos) as? CraftingMachineBlockEntity<*> ?: return@execute
                    blockEntity.dropExperience(player)
                }
            }
        }
        outputSlot.isInsertingAllowed = false
        root.add(outputSlot, 5.94, 1.8)

        root.validate(this)
    }

    override fun stillValid(player: Player): Boolean = true

    companion object {
        val SCREEN_ID = identifier("electric_furnace_screen")
    }
}