package me.steven.indrev.events.client

import com.mojang.blaze3d.systems.RenderSystem
import io.github.cottonmc.cotton.gui.client.ScreenDrawing
import io.github.cottonmc.cotton.gui.widget.data.HorizontalAlignment
import me.steven.indrev.api.IRPlayerEntityExtension
import me.steven.indrev.blocks.machine.MachineBlock
import me.steven.indrev.config.IRConfig
import me.steven.indrev.items.armor.IRModularArmorItem
import me.steven.indrev.items.misc.IRMachineUpgradeItem
import me.steven.indrev.utils.component1
import me.steven.indrev.utils.component2
import me.steven.indrev.utils.identifier
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.renderer.GameRenderer
import com.mojang.blaze3d.vertex.Tesselator
import com.mojang.blaze3d.vertex.VertexFormat
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.minecraft.client.renderer.texture.TextureAtlasSprite
import com.mojang.blaze3d.vertex.PoseStack
import net.minecraft.world.entity.EquipmentSlot.*
import net.minecraft.world.item.ArmorItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.inventory.InventoryMenu
import net.minecraft.world.phys.BlockHitResult

object IRHudRenderCallback : HudRenderCallback {

    override fun onHudRender(ctx: GuiGraphics, tickDelta: Float) {
        renderModularArmorHud(ctx)
        renderTierUpgrade(ctx)
    }

    private fun renderModularArmorHud(ctx: GuiGraphics) {
        val client = Minecraft.getInstance()
        val player = client.player
        if (player is IRPlayerEntityExtension && player.getMaxShieldDurability() > 0) {

            val color = player.inventory.getArmor(HEAD.index).let { (stack, item) ->
                if ((item as? IRModularArmorItem)?.equipmentSlot != HEAD) -1
                else item.getColor(stack)
            }
            val x = IRConfig.hud.renderPosX + 2
            val y = IRConfig.hud.renderPosY + 2

            val spriteId = when {
                player.shieldDurability == player.getMaxShieldDurability() -> DEFAULT
                player.isRegenerating -> REGENERATING
                player.shieldDurability <= player.getMaxShieldDurability() * 0.25 -> WARNING
                else -> DAMAGED
            }
            val sprite = client.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(spriteId)
            texturedRect(x + 5, y + 50, 16, 16, sprite, color, 0.8f)

            ScreenDrawing.texturedRect(ctx, x, y, 90, 62, HUD_MAIN, color, 0.8f)
            ScreenDrawing.texturedRect(ctx, x + 7, y + 33, 83, 20, HOLDER, color, 0.3f)
            val shieldText = "${player.shieldDurability.toInt()}/${player.getMaxShieldDurability().toInt()}"
            ScreenDrawing.drawStringWithShadow(ctx, shieldText, HorizontalAlignment.CENTER, x + 20, y + 56, client.font.width(shieldText), color)
            player.armorSlots.forEach { stack ->
                val item = stack.item as? ArmorItem ?: return@forEach
                val xOffset = 21 * when (item.equipmentSlot) {
                    FEET -> 3
                    LEGS -> 2
                    CHEST -> 1
                    HEAD -> 0
                    else -> return@forEach
                }
                ctx.renderItem(stack, x + 9 + xOffset, y + 35)
                //client.itemRenderer.renderGuiItemOverlay(client.textRenderer, stack, x + 9 + xOffset, y + 35)
            }
        }
    }

    private fun renderTierUpgrade(ctx: GuiGraphics) {
        val matrices = ctx.pose()
        val client = Minecraft.getInstance()
        val world = client.level ?: return
        val player = client.player ?: return
        val hit = Minecraft.getInstance().hitResult as? BlockHitResult ?: return
        val x = client.window.guiScaledWidth / 2
        val y = (client.window.guiScaledHeight / 2) + 8

        val stack = player.mainHandItem
        val item = stack.item as? IRMachineUpgradeItem ?: return
        val state = world.getBlockState(hit.blockPos)
        val block = state?.block as? MachineBlock

        ctx.renderItem(stack, x, y)

        if (block != null && block.registry.upgradeable && block.tier == item.from) {
            matrices.pushPose()
            matrices.scale(0.5f, 0.5f, 0.5f)
            ctx.drawString(client.font, "Right Click to upgrade machine", x + 16 + 64 + 64 + 64 + 42, y + 64 + 64 + 13, -1, true)
            matrices.popPose()

            ctx.renderItem(ItemStack(block), x + 8, y + 16)
            RenderSystem.disableDepthTest()
            ScreenDrawing.texturedRect(ctx, x + 8 + 16 + 2, y + 16, 16, 16, ARROW, -1)
            ScreenDrawing.texturedRect(ctx, x + 8 + 16 + 6, y + 18, 16, 16, CHECKMARK, -1)
            ctx.renderItem(ItemStack(block.registry.block(item.to)), x + 8 + 32 + 4, y + 16)
        } else {
            RenderSystem.disableDepthTest()
            ScreenDrawing.texturedRect(ctx, x + 5, y + 5, 16, 16, X, -1)
            RenderSystem.enableDepthTest()
            matrices.pushPose()
            matrices.scale(0.5f, 0.5f, 0.5f)

            val txt = when {
                block == null -> "This is not a machine"
                !block.registry.upgradeable -> "This machine does not accept tier upgrades"
                block.tier != item.from -> "This is not the right tier"
                else -> "This should not happen!"
            }

            ctx.drawString(client.font, txt,  x + 16 + 64 + 64 + 64 + 42, y+ 64 + 64 + 13, -1, true)
            matrices.popPose()
        }

    }


    fun texturedRect(
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        sprite: TextureAtlasSprite,
        color: Int,
        opacity: Float
    ) {
        val r = (color shr 16 and 255).toFloat() / 255.0f
        val g = (color shr 8 and 255).toFloat() / 255.0f
        val b = (color and 255).toFloat() / 255.0f
        RenderSystem.disableDepthTest()
        RenderSystem.depthMask(false)
        RenderSystem.enableBlend()
        RenderSystem.defaultBlendFunc()
        RenderSystem.setShader { GameRenderer.getPositionTexShader() }
        RenderSystem.setShaderColor(r, g, b, opacity)
        RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS)
        Tesselator.getInstance().run {
            builder.run {
                begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX)
                vertex(x.toDouble(), y + height.toDouble(), -90.0).uv(sprite.u0, sprite.v1).endVertex()
                vertex(x + width.toDouble(), y + height.toDouble(), -90.0).uv(sprite.u1, sprite.v1).endVertex()
                vertex(x + width.toDouble(), y.toDouble(), -90.0).uv(sprite.u1, sprite.v0).endVertex()
                vertex(x.toDouble(), y.toDouble(), -90.0).uv(sprite.u0, sprite.v0).endVertex()
            }
            end()
        }
        RenderSystem.depthMask(true)
        RenderSystem.enableDepthTest()
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f)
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