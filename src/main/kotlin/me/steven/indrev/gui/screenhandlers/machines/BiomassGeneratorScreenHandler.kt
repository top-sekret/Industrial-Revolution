package me.steven.indrev.gui.screenhandlers.machines

import io.github.cottonmc.cotton.gui.widget.WGridPanel
import io.github.cottonmc.cotton.gui.widget.WItemSlot
import me.steven.indrev.blockentities.generators.BiomassGeneratorBlockEntity
import me.steven.indrev.gui.screenhandlers.BIOMASS_GENERATOR_HANDLER
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.gui.widgets.machines.WCustomBar
import me.steven.indrev.gui.widgets.machines.fuelBar
import me.steven.indrev.gui.add
import me.steven.indrev.gui.configure
import me.steven.indrev.utils.identifier
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ContainerLevelAccess

class BiomassGeneratorScreenHandler(
    syncId: Int,
    playerInventory: Inventory,
    ctx: ContainerLevelAccess
) :
    IRGuiScreenHandler(
        BIOMASS_GENERATOR_HANDLER,
        syncId,
        playerInventory,
        ctx
    ) {
    init {
        val root = WGridPanel()
        setRootPanel(root)
        configure("block.indrev.biomass_generator", ctx, playerInventory, blockInventory!!)

        // Fuel input
        root.add(WItemSlot.of(blockInventory!!, 2), 4, 2)
        // Burning widget

        val wFuel = query<BiomassGeneratorBlockEntity, WCustomBar> { be -> fuelBar(be) }
        root.add(wFuel, 4.1, 1.1)
        wFuel.setSize(14, 14)

        root.validate(this)
    }

    override fun stillValid(player: Player): Boolean = true

    companion object {
        val SCREEN_ID = identifier("biomass_generator")
    }
}