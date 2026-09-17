package me.steven.indrev.gui.widgets.misc

import io.github.cottonmc.cotton.gui.client.ScreenDrawing
import io.github.cottonmc.cotton.gui.widget.WButton
import io.github.cottonmc.cotton.gui.widget.data.InputResult
import me.steven.indrev.utils.identifier
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.input.MouseButtonEvent

open class WBookEntryShortcut : WButton() {

    override fun paint(ctx: GuiGraphicsExtractor, x: Int, y: Int, mouseX: Int, mouseY: Int) {
        ScreenDrawing.texturedRect(ctx, x, y, width, height, ICON_IDENTIFIER, -1)
    }

    override fun onMouseDown(event: MouseButtonEvent, isRightClick: Boolean): InputResult {
        onClick(event, isRightClick)
        return InputResult.PROCESSED
    }

    override fun setSize(x: Int, y: Int) {
        this.width = x
        this.height = y
    }

    companion object {
        private val ICON_IDENTIFIER = identifier("textures/gui/help.png")
    }
}