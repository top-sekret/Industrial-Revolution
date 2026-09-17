package me.steven.indrev.gui.screenhandlers.machines

import io.github.cottonmc.cotton.gui.widget.WGridPanel
import io.github.cottonmc.cotton.gui.widget.data.HorizontalAlignment
import me.steven.indrev.blockentities.generators.HeatGeneratorBlockEntity
import me.steven.indrev.gui.screenhandlers.HEAT_GENERATOR_HANDLER
import me.steven.indrev.gui.screenhandlers.IRGuiScreenHandler
import me.steven.indrev.gui.widgets.machines.fluidTank
import me.steven.indrev.gui.widgets.misc.WStaticTooltip
import me.steven.indrev.gui.widgets.misc.WText
import me.steven.indrev.gui.add
import me.steven.indrev.gui.configure
import me.steven.indrev.utils.identifier
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.ContainerLevelAccess
import me.steven.indrev.utils.literal
import me.steven.indrev.utils.translatable
import net.minecraft.ChatFormatting

class HeatGeneratorScreenHandler(
    syncId: Int,
    playerInventory: Inventory,
    ctx: ContainerLevelAccess
) :
    IRGuiScreenHandler(
        HEAT_GENERATOR_HANDLER,
        syncId,
        playerInventory,
        ctx
    ) {
    init {
        val root = WGridPanel()
        setRootPanel(root)
        configure("block.indrev.heat_generator", ctx, playerInventory, blockInventory!!, invPos = 4.25)

        val info = WStaticTooltip()
        root.add(info, 2.3, 0.9)
        info.setSize(90, 55)

        ctx.execute { world, pos ->
            val blockEntity = world.getBlockEntity(pos) as? HeatGeneratorBlockEntity ?: return@execute
            val generatingText = WText({
                val consumptionRate = (blockEntity.getConsumptionRate(component!![HeatGeneratorBlockEntity.CONSUMPTION_RATIO_ID])).toString()
                translatable("gui.indrev.heatgen.title", literal(consumptionRate).withStyle(ChatFormatting.DARK_RED)).withStyle(ChatFormatting.RED)
            }, HorizontalAlignment.LEFT)
            root.add(generatingText, 2.5, 1.0)
        }
        root.add(WText(translatable("gui.indrev.heatgen.pertick").withStyle(ChatFormatting.RED), HorizontalAlignment.LEFT), 2.5, 1.6)

        val amount = WText({
            val ratio = component!!.get<Long>(HeatGeneratorBlockEntity.GENERATION_RATIO_ID)
            translatable("gui.indrev.heatgen.generating", literal(ratio.toString()).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.BLUE)
        }, HorizontalAlignment.LEFT)
        root.add(amount, 2.5, 2.6)

        root.add(WText(translatable("gui.indrev.heatgen.pertick").withStyle(ChatFormatting.BLUE), HorizontalAlignment.LEFT), 2.5, 3.2)

        withBlockEntity<HeatGeneratorBlockEntity> { be ->
            val fluid = fluidTank(be, HeatGeneratorBlockEntity.TANK_ID)
            root.add(fluid, 8.0, 0.6)
        }

        root.validate(this)
    }

    companion object {
        val SCREEN_ID = identifier("heat_generator_screen")
    }
}