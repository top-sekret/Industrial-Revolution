package me.steven.indrev.events.client

import io.github.cottonmc.cotton.gui.client.ScreenDrawing
import io.github.cottonmc.cotton.gui.widget.data.HorizontalAlignment
import me.steven.indrev.api.IRPlayerEntityExtension
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.config.IRConfig
import me.steven.indrev.items.armor.IRModularArmorItem
import me.steven.indrev.items.misc.IRMachineUpgradeItem
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.data.AtlasIds
import net.minecraft.world.entity.EquipmentSlot.*
import net.minecraft.world.item.ItemStack
import net.minecraft.world.phys.BlockHitResult

object IRHudRenderCallback : HudElement {

    init {
        HudElementRegistry.addLast(identifier("hud"), this)
    }

    override fun extractRenderState(ctx: GuiGraphicsExtractor, deltaTracker: DeltaTracker) {
        renderModularArmorHud(ctx)
        renderTierUpgrade(ctx)
    }

    private fun renderModularArmorHud(ctx: GuiGraphicsExtractor) {
        val client = Minecraft.getInstance()
        val player = client.player
        if (player is IRPlayerEntityExtension && player.getMaxShieldDurability() > 0) {

            val headStack = player.getItemBySlot(HEAD)
            val color = (headStack.item as? IRModularArmorItem)?.let { it.getColor(headStack) } ?: -1
            val x = IRConfig.hud.renderPosX + 2
            val y = IRConfig.hud.renderPosY + 2

            val spriteId = when {
                player.shieldDurability == player.getMaxShieldDurability() -> DEFAULT
                player.isRegenerating -> REGENERATING
                player.shieldDurability <= player.getMaxShieldDurability() * 0.25 -> WARNING
                else -> DAMAGED
            }
            // 26.2: AtlasManager is keyed by atlas definition id, not texture location
            val sprite = client.atlasManager.getAtlasOrThrow(AtlasIds.BLOCKS).getSprite(spriteId)
            ctx.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x + 5, y + 50, 16, 16)

            ScreenDrawing.texturedRect(ctx, x, y, 90, 62, HUD_MAIN, color, 0.8f)
            ScreenDrawing.texturedRect(ctx, x + 7, y + 33, 83, 20, HOLDER, color, 0.3f)
            val shieldText = "${player.shieldDurability.toInt()}/${player.getMaxShieldDurability().toInt()}"
            ScreenDrawing.drawStringWithShadow(ctx, shieldText, HorizontalAlignment.CENTER, x + 20, y + 56, client.font.width(shieldText), color)
            listOf(HEAD, CHEST, LEGS, FEET).forEach { slot ->
                val stack = player.getItemBySlot(slot)
                if (stack.isEmpty) return@forEach
                val xOffset = 21 * when (slot) {
                    FEET -> 3
                    LEGS -> 2
                    CHEST -> 1
                    HEAD -> 0
                    else -> return@forEach
                }
                ctx.item(stack, x + 9 + xOffset, y + 35)
            }
        }
    }

    private fun renderTierUpgrade(ctx: GuiGraphicsExtractor) {
        val matrices = ctx.pose()
        val client = Minecraft.getInstance()
        val world = client.level ?: return
        val player = client.player ?: return
        val hit = Minecraft.getInstance().hitResult as? BlockHitResult ?: return
        val x = ctx.guiWidth() / 2
        val y = ctx.guiHeight() / 2 + 8

        val stack = player.mainHandItem
        val item = stack.item as? IRMachineUpgradeItem ?: return
        val state = world.getBlockState(hit.blockPos)
        val block = state?.block as? MachineBlock

        ctx.item(stack, x, y)

        if (block != null && block.registry.upgradeable && block.tier == item.from) {
            matrices.pushMatrix()
            matrices.scale(0.5f, 0.5f)
            ctx.text(client.font, "Right Click to upgrade machine", x + 16 + 64 + 64 + 64 + 42, y + 64 + 64 + 13, -1, true)
            matrices.popMatrix()

            ctx.item(ItemStack(block), x + 8, y + 16)
            ScreenDrawing.texturedRect(ctx, x + 8 + 16 + 2, y + 16, 16, 16, ARROW, -1)
            ScreenDrawing.texturedRect(ctx, x + 8 + 16 + 6, y + 18, 16, 16, CHECKMARK, -1)
            ctx.item(ItemStack(block.registry.block(item.to)), x + 8 + 32 + 4, y + 16)
        } else {
            ScreenDrawing.texturedRect(ctx, x + 5, y + 5, 16, 16, X, -1)
            matrices.pushMatrix()
            matrices.scale(0.5f, 0.5f)

            val txt = when {
                block == null -> "This is not a machine"
                !block.registry.upgradeable -> "This machine does not accept tier upgrades"
                block.tier != item.from -> "This is not the right tier"
                else -> "This should not happen!"
            }

            ctx.text(client.font, txt, x + 16 + 64 + 64 + 64 + 42, y + 64 + 64 + 13, -1, true)
            matrices.popMatrix()
        }
    }

    private val WARNING = identifier("gui/hud_warning")
    private val REGENERATING = identifier("gui/hud_regenerating")
    private val DAMAGED = identifier("gui/hud_damaged")
    private val DEFAULT = identifier("gui/hud_default")
    private val HUD_MAIN = identifier("textures/gui/hud_main.png")
    private val HOLDER = identifier("textures/gui/hud_armor_holder.png")

    private val CHECKMARK = identifier("textures/gui/checkmark.png")
    private val X = identifier("textures/gui/x.png")
    private val ARROW = identifier("textures/gui/widget_processing_empty.png")
}
