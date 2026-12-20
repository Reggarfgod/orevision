package com.reggarf.mods.orevision.scanner;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.AABB;

public final class EspGeometry {

    private EspGeometry() {
    }

    public static void drawFilledBox(VertexConsumer vc, PoseStack.Pose pose, AABB box, int argb, float alphaScale) {
        float a = (((argb >>> 24) & 0xFF) / 255.0f) * alphaScale;
        if (a <= 0.004f) return;
        float r = ((argb >> 16) & 0xFF) / 255.0f;
        float g = ((argb >> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;

        float x1 = (float) box.minX;
        float y1 = (float) box.minY;
        float z1 = (float) box.minZ;
        float x2 = (float) box.maxX;
        float y2 = (float) box.maxY;
        float z2 = (float) box.maxZ;

        // Bottom (-Y)
        quad(vc, pose, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, b, a);
        // Top (+Y)
        quad(vc, pose, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1, r, g, b, a);
        // North (-Z)
        quad(vc, pose, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1, r, g, b, a);
        // South (+Z)
        quad(vc, pose, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, r, g, b, a);
        // West (-X)
        quad(vc, pose, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, r, g, b, a);
        // East (+X)
        quad(vc, pose, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2, r, g, b, a);
    }

    public static void drawOutlineBox(VertexConsumer vc, PoseStack.Pose pose, AABB box, int argb, float alphaScale) {
        float a = (((argb >>> 24) & 0xFF) / 255.0f) * alphaScale;
        if (a <= 0.004f) return;
        float r = ((argb >> 16) & 0xFF) / 255.0f;
        float g = ((argb >> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;

        float x1 = (float) box.minX;
        float y1 = (float) box.minY;
        float z1 = (float) box.minZ;
        float x2 = (float) box.maxX;
        float y2 = (float) box.maxY;
        float z2 = (float) box.maxZ;

        // Bottom edges
        line(vc, pose, x1, y1, z1, x2, y1, z1, r, g, b, a);
        line(vc, pose, x2, y1, z1, x2, y1, z2, r, g, b, a);
        line(vc, pose, x2, y1, z2, x1, y1, z2, r, g, b, a);
        line(vc, pose, x1, y1, z2, x1, y1, z1, r, g, b, a);

        // Top edges
        line(vc, pose, x1, y2, z1, x2, y2, z1, r, g, b, a);
        line(vc, pose, x2, y2, z1, x2, y2, z2, r, g, b, a);
        line(vc, pose, x2, y2, z2, x1, y2, z2, r, g, b, a);
        line(vc, pose, x1, y2, z2, x1, y2, z1, r, g, b, a);

        // Vertical edges
        line(vc, pose, x1, y1, z1, x1, y2, z1, r, g, b, a);
        line(vc, pose, x2, y1, z1, x2, y2, z1, r, g, b, a);
        line(vc, pose, x2, y1, z2, x2, y2, z2, r, g, b, a);
        line(vc, pose, x1, y1, z2, x1, y2, z2, r, g, b, a);
    }

    public static void drawCornerBox(VertexConsumer vc, PoseStack.Pose pose, AABB box, int argb, float alphaScale) {
        float a = (((argb >>> 24) & 0xFF) / 255.0f) * alphaScale;
        if (a <= 0.004f) return;
        float r = ((argb >> 16) & 0xFF) / 255.0f;
        float g = ((argb >> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;

        float x1 = (float) box.minX;
        float y1 = (float) box.minY;
        float z1 = (float) box.minZ;
        float x2 = (float) box.maxX;
        float y2 = (float) box.maxY;
        float z2 = (float) box.maxZ;

        float lx = (x2 - x1) * 0.28f;
        float ly = (y2 - y1) * 0.28f;
        float lz = (z2 - z1) * 0.28f;

        // 4 bottom corners
        corner(vc, pose, x1, y1, z1, +lx, +ly, +lz, r, g, b, a);
        corner(vc, pose, x2, y1, z1, -lx, +ly, +lz, r, g, b, a);
        corner(vc, pose, x2, y1, z2, -lx, +ly, -lz, r, g, b, a);
        corner(vc, pose, x1, y1, z2, +lx, +ly, -lz, r, g, b, a);

        // 4 top corners
        corner(vc, pose, x1, y2, z1, +lx, -ly, +lz, r, g, b, a);
        corner(vc, pose, x2, y2, z1, -lx, -ly, +lz, r, g, b, a);
        corner(vc, pose, x2, y2, z2, -lx, -ly, -lz, r, g, b, a);
        corner(vc, pose, x1, y2, z2, +lx, -ly, -lz, r, g, b, a);
    }

    private static void corner(
            VertexConsumer vc, PoseStack.Pose pose,
            float x, float y, float z,
            float dx, float dy, float dz,
            float r, float g, float b, float a
    ) {
        line(vc, pose, x, y, z, x + dx, y, z, r, g, b, a);
        line(vc, pose, x, y, z, x, y + dy, z, r, g, b, a);
        line(vc, pose, x, y, z, x, y, z + dz, r, g, b, a);
    }

    public static void drawLine(
            VertexConsumer vc, PoseStack.Pose pose,
            double x1, double y1, double z1,
            double x2, double y2, double z2,
            int argb, float alphaScale
    ) {
        float a = (((argb >>> 24) & 0xFF) / 255.0f) * alphaScale;
        if (a <= 0.004f) return;
        float r = ((argb >> 16) & 0xFF) / 255.0f;
        float g = ((argb >> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        line(vc, pose, (float) x1, (float) y1, (float) z1, (float) x2, (float) y2, (float) z2, r, g, b, a);
    }

    private static void line(
            VertexConsumer vc, PoseStack.Pose pose,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float r, float g, float b, float a
    ) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;
        float lenSq = dx * dx + dy * dy + dz * dz;
        if (lenSq < 1.0e-8f) return;
        float invLen = (float) (1.0 / Math.sqrt(lenSq));
        float nx = dx * invLen;
        float ny = dy * invLen;
        float nz = dz * invLen;
        vc.addVertex(pose, x1, y1, z1).setColor(r, g, b, a).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x2, y2, z2).setColor(r, g, b, a).setNormal(pose, nx, ny, nz);
    }

    private static void quad(
            VertexConsumer vc, PoseStack.Pose pose,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            float x3, float y3, float z3,
            float x4, float y4, float z4,
            float r, float g, float b, float a
    ) {
        vc.addVertex(pose, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(pose, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(pose, x3, y3, z3).setColor(r, g, b, a);
        vc.addVertex(pose, x4, y4, z4).setColor(r, g, b, a);
    }
}
