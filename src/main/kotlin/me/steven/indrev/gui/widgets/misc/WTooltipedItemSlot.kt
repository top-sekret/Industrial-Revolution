package me.steven.indrev.gui.widgets.misc

import io.github.cottonmc.cotton.gui.widget.WItemSlot
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.Container
import net.minecraft.network.chat.Component
import org.joml.Vector2i

open class WTooltipedItemSlot(
    private val emptyTooltip: MutableList<Component>,
    private val inventory: Container,
    private val startIndex: Int = 0,
    private val slotsWide: Int = 1,
    private val slotsHigh: Int = 1,
    big: Boolean = false
) : WItemSlot(inventory, startIndex, slotsWide, slotsHigh, big) {

    override fun renderTooltip(ctx: GuiGraphics, x: Int, y: Int, tX: Int, tY: Int) {
        val slots = startIndex until startIndex + (slotsHigh * slotsWide)
        if (emptyTooltip.size != 0 && slots.all { inventory.getItem(it).isEmpty }) {
            val screen = Minecraft.getInstance().screen
            screen?.setTooltipForNextRenderPass(emptyTooltip.map { it.getVisualOrderText() },
                { _, _, _, _, _, _-> Vector2i(tX + x, tY + y) }, false)
        }
    }

    companion object {
        fun of(inventory: Container, index: Int, vararg emptyTooltip: Component): WTooltipedItemSlot =
            WTooltipedItemSlot(emptyTooltip.toMutableList(), inventory, index)

        fun of(
            inventory: Container,
            startIndex: Int,
            slotsWide: Int,
            slotsHigh: Int,
            vararg emptyTooltip: Component
        ): WTooltipedItemSlot = WTooltipedItemSlot(emptyTooltip.toMutableList(), inventory, startIndex, slotsWide, slotsHigh)
    }
}