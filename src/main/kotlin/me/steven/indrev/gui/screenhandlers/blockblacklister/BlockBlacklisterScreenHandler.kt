package me.steven.indrev.gui.screenhandlers.blockblacklister

import io.github.cottonmc.cotton.gui.client.BackgroundPainter
import io.github.cottonmc.cotton.gui.client.LightweightGuiDescription
import io.github.cottonmc.cotton.gui.client.ScreenDrawing
import io.github.cottonmc.cotton.gui.impl.LibGuiCommon
import io.github.cottonmc.cotton.gui.widget.WButton
import io.github.cottonmc.cotton.gui.widget.WGridPanel
import io.github.cottonmc.cotton.gui.widget.WLabel
import io.github.cottonmc.cotton.gui.widget.WWidget
import io.github.cottonmc.cotton.gui.widget.data.HorizontalAlignment
import io.github.cottonmc.cotton.gui.widget.data.InputResult
import io.github.cottonmc.cotton.gui.widget.data.Insets
import me.steven.indrev.packets.common.UpdateMiningDrillBlockBlacklistPacket
import me.steven.indrev.tools.modular.DrillModule
import me.steven.indrev.utils.literal
import me.steven.indrev.utils.translatable
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.item.ItemStack
import net.minecraft.resources.ResourceLocation
import net.minecraft.core.BlockPos
import kotlin.random.Random

class BlockBlacklisterScreenHandler : LightweightGuiDescription() {
    init {
        val panel = WGridPanel()
        this.rootPanel = panel
        panel.insets = Insets(7,7,7,56)

        val stack = { Minecraft.getInstance().player!!.mainHandItem }
        val range = DrillModule.RANGE.getLevel(stack())
        if (range <= 0) {
            panel.add(WLabel(literal("Install at least one Range Module to unlock functionality.")), 0, 0)
        } else {
            for (x in -range..range) {
                for (y in -range..range) {
                    val pos = BlockPos(x, -y, 0)
                    panel.add(WToggleBlock(pos, stack), x + range, y + range)
                }
            }
        }

        panel.add(WLabel(literal("Tools")).let { it.setHorizontalAlignment(HorizontalAlignment.CENTER) }, range * 2 + 2, 0)
        val buttonFlipY = WButton(translatable("Mirror vertically"))
        buttonFlipY.onClick = Runnable {
            val buf = PacketByteBufs.create()
            buf.writeInt(UpdateMiningDrillBlockBlacklistPacket.Mode.FLIP_Y.ordinal)
            ClientPlayNetworking.send(UpdateMiningDrillBlockBlacklistPacket.UPDATE_BLACKLIST_PACKET, buf)
        }
        panel.add(buttonFlipY, range * 2 + 2, 1)
        buttonFlipY.setSize(20, 20)

        val buttonFlipX = WButton(translatable("Mirror horizontally"))
        buttonFlipX.onClick = Runnable {
            val buf = PacketByteBufs.create()
            buf.writeInt(UpdateMiningDrillBlockBlacklistPacket.Mode.FLIP_X.ordinal)
            ClientPlayNetworking.send(UpdateMiningDrillBlockBlacklistPacket.UPDATE_BLACKLIST_PACKET, buf)
        }
        panel.add(buttonFlipX, range * 2 + 4, 1)
        buttonFlipX.setSize(20, 20)

        val buttonRotX90 = WButton(translatable("Rotate 90º"))
        buttonRotX90.onClick = Runnable {
            val buf = PacketByteBufs.create()
            buf.writeInt(UpdateMiningDrillBlockBlacklistPacket.Mode.ROT_X_90_CLOCKWISE.ordinal)
            ClientPlayNetworking.send(UpdateMiningDrillBlockBlacklistPacket.UPDATE_BLACKLIST_PACKET, buf)
        }
        panel.add(buttonRotX90, range * 2 + 2, 3)
        buttonRotX90.setSize(20, 20)

        val buttonRotX90CCW = WButton(translatable("Rotate 90º Counterclockwise"))
        buttonRotX90CCW.onClick = Runnable {
            val buf = PacketByteBufs.create()
            buf.writeInt(UpdateMiningDrillBlockBlacklistPacket.Mode.ROT_X_90_COUNTERCLOCKWISE.ordinal)
            ClientPlayNetworking.send(UpdateMiningDrillBlockBlacklistPacket.UPDATE_BLACKLIST_PACKET, buf)
        }
        panel.add(buttonRotX90CCW, range * 2 + 4, 3)
        buttonRotX90CCW.setSize(20, 20)

        val buttonInvert = WButton(translatable("Invert"))
        buttonInvert.onClick = Runnable {
            val buf = PacketByteBufs.create()
            buf.writeInt(UpdateMiningDrillBlockBlacklistPacket.Mode.INVERT.ordinal)
            ClientPlayNetworking.send(UpdateMiningDrillBlockBlacklistPacket.UPDATE_BLACKLIST_PACKET, buf)
        }
        panel.add(buttonInvert, range * 2 + 2, 5)
        buttonInvert.setSize(20, 20)

        val buttonClear = WButton(translatable("Reset"))
        buttonClear.onClick = Runnable {
            val buf = PacketByteBufs.create()
            buf.writeInt(UpdateMiningDrillBlockBlacklistPacket.Mode.CLEAR.ordinal)
            ClientPlayNetworking.send(UpdateMiningDrillBlockBlacklistPacket.UPDATE_BLACKLIST_PACKET, buf)
        }
        panel.add(buttonClear, range * 2 + 4, 5)
        buttonClear.setSize(20, 20)

        panel.validate(this)
    }

    override fun addPainters() {
        rootPanel.backgroundPainter = BackgroundPainter.createLightDarkVariants(
            BackgroundPainter.createNinePatch(ResourceLocation(LibGuiCommon.MOD_ID, "textures/widget/panel_light.png")).setRightPadding(-35),
            BackgroundPainter.createNinePatch(ResourceLocation(LibGuiCommon.MOD_ID, "textures/widget/panel_dark.png")).setRightPadding(-35)
        )
    }

    class WToggleBlock(private val pos: BlockPos, private val stack: () -> ItemStack) : WWidget() {

        private val isSelected: Boolean get() = !DrillModule.getBlacklistedPositions(stack()).contains(pos)
        
        private val texture = run {
            if (pos.x == 0 && pos.y == 0) return@run ResourceLocation("textures/block/bedrock.png")
            val r = Random.nextFloat()
            when {
                r < 0.0003 -> ResourceLocation("textures/block/emerald_ore.png")
                r < 0.0008 -> ResourceLocation("textures/block/diamond_ore.png")
                r < 0.025 -> ResourceLocation("textures/block/gold_ore.png")
                r < 0.05 -> ResourceLocation("textures/block/iron_ore.png")
                r < 0.1 -> ResourceLocation("textures/block/coal_ore.png")
                r < 0.2 -> ResourceLocation("textures/block/cobblestone.png")
                else -> ResourceLocation("textures/block/stone.png")
            }
        }


        override fun paint(context: GuiGraphics?, x: Int, y: Int, mouseX: Int, mouseY: Int) {
            ScreenDrawing.coloredRect(context, x - 1, y - 1, width + 2, height + 2, 0xFF000000.toInt())
            ScreenDrawing.texturedRect(context, x, y, width, height, texture, -1)
            if (!isSelected) {
                ScreenDrawing.coloredRect(context, x, y, width, height, 0xAA000000.toInt())
            }
        }


        override fun onClick(x: Int, y: Int, button: Int): InputResult {
            val buf = PacketByteBufs.create()
            buf.writeInt(UpdateMiningDrillBlockBlacklistPacket.Mode.SINGLE.ordinal)
            buf.writeBlockPos(pos)
            ClientPlayNetworking.send(UpdateMiningDrillBlockBlacklistPacket.UPDATE_BLACKLIST_PACKET, buf)
            return InputResult.PROCESSED
        }
    }
}