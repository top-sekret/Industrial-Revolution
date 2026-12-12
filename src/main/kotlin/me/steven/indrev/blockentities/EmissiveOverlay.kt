package me.steven.indrev.blockentities

import com.mojang.blaze3d.vertex.PoseStack
import me.steven.indrev.utils.FULL_LIGHT
import net.fabricmc.fabric.api.client.renderer.v1.mesh.Mesh
import net.minecraft.client.renderer.SubmitNodeCollector
import net.minecraft.client.renderer.rendertype.RenderType
import net.minecraft.client.renderer.texture.OverlayTexture
import org.joml.Vector3f

/**
 * 26.2: per-quad emissive in the chunk mesh is write-only, so emissive overlays (cable centers/
 * wires, machine "working" glows) are baked as separate meshes and drawn here fullbright via a
 * BER. The overlay coincides with its base layer in the chunk mesh, so it is pushed outward along
 * the face normal by [EMISSIVE_OVERLAY_DEPTH_OFFSET] to win the depth test. Normals are computed
 * from positions because copyNormal can return zero (per-vertex data is dropped like lightmaps),
 * which would silently zero the offset.
 */
const val EMISSIVE_OVERLAY_DEPTH_OFFSET = 0.002f

fun drawEmissiveOverlay(
    mesh: Mesh,
    poseStack: PoseStack,
    collector: SubmitNodeCollector,
    renderType: RenderType,
    brightness: Float = 1f
) {
    collector.submitCustomGeometry(poseStack, renderType) { pose, buffer ->
        val p = Array(4) { Vector3f() }
        val e1 = Vector3f()
        val e2 = Vector3f()
        val n = Vector3f()
        mesh.forEach { quad ->
            for (i in 0..3) quad.copyPos(i, p[i])
            // 26.2: copyNormal can return zero, so derive the face normal from positions, oriented
            // outward from the block center.
            e1.set(p[1]).sub(p[0])
            e2.set(p[2]).sub(p[0])
            n.set(e1).cross(e2)
            if (n.lengthSquared() < 1.0e-8f) n.set(0f, 1f, 0f) else n.normalize()
            val cx = (p[0].x + p[1].x + p[2].x + p[3].x) * 0.25f
            val cy = (p[0].y + p[1].y + p[2].y + p[3].y) * 0.25f
            val cz = (p[0].z + p[1].z + p[2].z + p[3].z) * 0.25f
            if (n.x * (cx - 0.5f) + n.y * (cy - 0.5f) + n.z * (cz - 0.5f) < 0f) n.negate()
            for (i in 0..3) {
                val c = quad.color(i)
                buffer.addVertex(
                    pose,
                    p[i].x + n.x * EMISSIVE_OVERLAY_DEPTH_OFFSET, p[i].y + n.y * EMISSIVE_OVERLAY_DEPTH_OFFSET, p[i].z + n.z * EMISSIVE_OVERLAY_DEPTH_OFFSET
                )
                    .setColor(((c shr 16) and 0xFF) / 255f * brightness, ((c shr 8) and 0xFF) / 255f * brightness, (c and 0xFF) / 255f * brightness, ((c ushr 24) and 0xFF) / 255f)
                    .setUv(quad.u(i), quad.v(i))
                    .setLight(FULL_LIGHT)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setNormal(n.x, n.y, n.z)
            }
        }
    }
}