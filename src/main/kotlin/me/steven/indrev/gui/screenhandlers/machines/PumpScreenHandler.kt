package me.steven.indrev.gui.screenhandlers.machines

import io.github.cottonmc.cotton.gui.widget.WDynamicLabel
import io.github.cottonmc.cotton.gui.widget.WGridPanel
import io.github.cottonmc.cotton.gui.widget.WLabel
import me.steven.indrev.blockentities.farms.PumpBlockEntity
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.gui.screenhandlers.PUMP_HANDLER
import me.steven.indrev.gui.widgets.machines.fluidTank
import me.steven.indrev.gui.configure
import me.steven.indrev.utils.identifier
import me.steven.indrev.utils.literal
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ContainerLevelAccess

class PumpScreenHandler(syncId: Int, playerInventory: Inventory, ctx: ContainerLevelAccess) :
    IRGuiScreenHandler(
        PUMP_HANDLER,
        syncId,
        playerInventory,
        ctx
    ) {
    init {
        val root = WGridPanel()
        setRootPanel(root)
        configure("block.indrev.pump", ctx, playerInventory, blockInventory!!)
        withBlockEntity<PumpBlockEntity> { be ->
            val fluid = fluidTank(be, PumpBlockEntity.TANK_ID)
            root.add(fluid, 8, 1)
        }

        root.add(WLabel(literal("1 bucket every")), 1, 1)
        root.add(WDynamicLabel { "${component!!.get<Int>(PumpBlockEntity.SPEED_ID)} ticks" }, 1, 2)


        root.validate(this)
    }

    override fun stillValid(player: Player): Boolean = true

    companion object {
        val SCREEN_ID = identifier("pump_screen")
    }
}