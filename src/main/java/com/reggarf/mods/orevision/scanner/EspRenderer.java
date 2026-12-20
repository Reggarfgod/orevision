package com.reggarf.mods.orevision.scanner;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.reggarf.mods.orevision.config.*;
import com.reggarf.mods.orevision.util.ColorUtil;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Team;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

//? if >=26.1 {
/*import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
//? if fabric {
/^import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
^///?} elif neoforge {
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
//?}
*///?} else {
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.lwjgl.opengl.GL11;
//? if fabric {
/*import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
*///?} elif neoforge {
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
//?}
//?}

import java.util.ArrayList;
import java.util.List;

public final class EspRenderer {

    private static final int MAX_BLOCK_LABELS = 64;
    private static volatile List<ScreenBox2D> screenBoxes2D = List.of();

    private EspRenderer() {
    }

    public static List<ScreenBox2D> getScreenBoxes2D() {
        return screenBoxes2D;
    }

    public static void clearScreenBoxes2D() {
        screenBoxes2D = List.of();
    }

    //? if >=26.1 {
    /*//? if fabric {
    /^public static void onFabricExtract(LevelExtractionContext ctx) {
        CameraRenderState crs = ctx.levelState().cameraRenderState;
        emitGizmosForFrame(
                ctx.level(),
                ctx.camera(),
                crs.viewRotationMatrix,
                crs.projectionMatrix,
                crs.cullFrustum,
                ctx.deltaTracker().getGameTimeDeltaPartialTick(true)
        );
    }
    ^///?} elif neoforge {
    public static void onExtractLevelRenderState(ExtractLevelRenderStateEvent event) {
        CameraRenderState crs = event.getRenderState().cameraRenderState;
        emitGizmosForFrame(
                event.getLevel(),
                event.getCamera(),
                crs.viewRotationMatrix,
                crs.projectionMatrix,
                event.getFrustum(),
                event.getDeltaTracker().getGameTimeDeltaPartialTick(true)
        );
    }
    //?}

    private static void emitGizmosForFrame(ClientLevel level, Camera camera, Matrix4f modelViewMatrix,
                                           Matrix4f projectionMatrix, Frustum frustum, float partialTick) {
        if (OreVisionConfig.isKilled()) {
            screenBoxes2D = List.of();
            return;
        }
        ModSettings s = OreVisionConfig.settings();
        if (!s.masterEnabled) {
            screenBoxes2D = List.of();
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (level == null || mc.player == null) {
            screenBoxes2D = List.of();
            return;
        }

        Vec3 camPos = camera.position();
        boolean throughWalls = s.depthMode == DepthMode.THROUGH_WALLS;
        Matrix4f viewProj = new Matrix4f(projectionMatrix).mul(modelViewMatrix);
        int guiW = mc.getWindow().getGuiScaledWidth();
        int guiH = mc.getWindow().getGuiScaledHeight();

        List<RenderTarget> boxTargets = new ArrayList<>();
        List<RenderTarget> tracerTargets = new ArrayList<>();
        List<LabelTarget> labelTargets = new ArrayList<>();
        List<SkeletonTarget> skeletonTargets = new ArrayList<>();
        List<ScreenBox2D> projected2D = new ArrayList<>();

        collectBlockTargets(level, s, camPos, boxTargets, tracerTargets, labelTargets);
        collectEntityAndPlayerTargets(mc, level, s, camPos, partialTick, viewProj, guiW, guiH,
                boxTargets, tracerTargets, labelTargets, skeletonTargets, projected2D);

        screenBoxes2D = projected2D.isEmpty() ? List.of() : projected2D;
        if (boxTargets.isEmpty() && tracerTargets.isEmpty() && labelTargets.isEmpty() && skeletonTargets.isEmpty()) return;

        //? if >=26.3 {
        /^try (Gizmos.TemporaryCollection ignored = mc.levelExtractor.collectPerFrameMainThreadGizmos()) {
        ^///?} else {
        try (Gizmos.TemporaryCollection ignored = mc.levelRenderer.collectPerFrameGizmos()) {
        //?}
            float lineWidth = Math.max(1.0f, s.lineWidth);
            for (RenderTarget t : boxTargets) {
                if (frustum != null && !frustum.isVisible(t.box)) continue;
                int fillArgb = (t.mode == BoxRenderMode.FILLED || t.mode == BoxRenderMode.BOTH) && s.fillOpacity > 0.01f
                        ? withAlpha(t.color, s.fillOpacity) : 0;
                int strokeArgb = (t.mode == BoxRenderMode.OUTLINE || t.mode == BoxRenderMode.BOTH) && s.outlineOpacity > 0.01f
                        ? withAlpha(t.color, s.outlineOpacity) : 0;

                if (t.mode == BoxRenderMode.CORNER && s.outlineOpacity > 0.01f) {
                    emitCornerBoxGizmo(t.box, withAlpha(t.color, s.outlineOpacity), lineWidth, throughWalls);
                } else if (fillArgb != 0 || strokeArgb != 0) {
                    GizmoProperties props = Gizmos.cuboid(t.box, GizmoStyle.strokeAndFill(strokeArgb, strokeArgb != 0 ? lineWidth : 0.0f, fillArgb));
                    if (throughWalls) props.setAlwaysOnTop();
                }
            }

            if (s.outlineOpacity > 0.01f) {
                for (SkeletonTarget sk : skeletonTargets) {
                    if (frustum != null && !frustum.isVisible(sk.box)) continue;
                    emitPlayerSkeletonGizmos(sk, s.outlineOpacity, lineWidth, throughWalls);
                }
            }

            if (!tracerTargets.isEmpty()) {
                Vector3f look = new Vector3f(camera.forwardVector());
                Vector3f up = new Vector3f(camera.upVector());
                double ox = camPos.x + look.x * 0.5;
                double oy = camPos.y + look.y * 0.5;
                double oz = camPos.z + look.z * 0.5;
                if (s.tracerOrigin == TracerOrigin.BOTTOM) {
                    ox -= up.x * 0.18;
                    oy -= up.y * 0.18;
                    oz -= up.z * 0.18;
                }
                Vec3 origin = new Vec3(ox, oy, oz);
                float tracerWidth = Math.max(1.0f, Math.min(3.5f, lineWidth * 0.8f));
                float tracerAlpha = Math.max(0.4f, s.outlineOpacity * 0.85f);
                for (RenderTarget t : tracerTargets) {
                    Vec3 target = t.box.getCenter();
                    Gizmos.line(origin, target, withAlpha(t.color, tracerAlpha), tracerWidth).setAlwaysOnTop();
                }
            }

            if (s.labelsEnabled && !labelTargets.isEmpty()) {
                for (LabelTarget label : labelTargets) {
                    Vec3 pos = new Vec3(label.x, label.y, label.z);
                    double dist = camPos.distanceTo(pos);
                    if (dist < 0.5) continue;
                    float scale = (float) (0.28f * s.labelScale * Math.max(0.75, Math.min(2.5, dist * 0.08)));
                    float subScale = scale * 0.85f;
                    // DrawableGizmoPrimitives renders text at scale / 16.0 per glyph pixel, so 10px line step matches font height.
                    double lineStep = 10.0 * (subScale / 16.0);
                    int count = label.lines.size();
                    double headerY = count > 0
                            ? pos.y + (count - 1) * lineStep + 10.0 * (scale / 16.0)
                            : pos.y;
                    GizmoProperties top = Gizmos.billboardText(
                            label.text, new Vec3(pos.x, headerY, pos.z),
                            TextGizmo.Style.forColorAndCentered(label.color | 0xFF000000).withScale(scale)
                    );
                    if (throughWalls) top.setAlwaysOnTop();
                    for (int i = 0; i < count; i++) {
                        double lineY = pos.y + (count - 1 - i) * lineStep;
                        GizmoProperties sub = Gizmos.billboardText(
                                label.lines.get(i), new Vec3(pos.x, lineY, pos.z),
                                TextGizmo.Style.forColorAndCentered(0xFFE2E8F0).withScale(subScale)
                        );
                        if (throughWalls) sub.setAlwaysOnTop();
                    }
                }
            }
        }
    }

    private static int withAlpha(int argb, float opacity) {
        int a = Mth.clamp(Math.round(opacity * 255.0f), 0, 255);
        return (a << 24) | (argb & 0xFFFFFF);
    }

    private static void emitCornerBoxGizmo(AABB box, int color, float width, boolean throughWalls) {
        double dx = (box.maxX - box.minX) * 0.25;
        double dy = (box.maxY - box.minY) * 0.25;
        double dz = (box.maxZ - box.minZ) * 0.25;
        double[] xs = {box.minX, box.maxX};
        double[] ys = {box.minY, box.maxY};
        double[] zs = {box.minZ, box.maxZ};
        for (int xi = 0; xi < 2; xi++) {
            double sx = xi == 0 ? dx : -dx;
            for (int yi = 0; yi < 2; yi++) {
                double sy = yi == 0 ? dy : -dy;
                for (int zi = 0; zi < 2; zi++) {
                    double sz = zi == 0 ? dz : -dz;
                    Vec3 c = new Vec3(xs[xi], ys[yi], zs[zi]);
                    GizmoProperties p1 = Gizmos.line(c, c.add(sx, 0, 0), color, width);
                    GizmoProperties p2 = Gizmos.line(c, c.add(0, sy, 0), color, width);
                    GizmoProperties p3 = Gizmos.line(c, c.add(0, 0, sz), color, width);
                    if (throughWalls) {
                        p1.setAlwaysOnTop();
                        p2.setAlwaysOnTop();
                        p3.setAlwaysOnTop();
                    }
                }
            }
        }
    }

    private static void emitPlayerSkeletonGizmos(SkeletonTarget sk, float alphaScale, float width, boolean throughWalls) {
        AbstractClientPlayer p = sk.player;
        float pt = sk.partialTick;
        float s = 0.9375f / 16.0f;
        int col = withAlpha(sk.color, alphaScale);

        double bodyYaw = Math.toRadians(Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot));
        double fwdX = -Math.sin(bodyYaw);
        double fwdZ = Math.cos(bodyYaw);
        double rightX = -Math.cos(bodyYaw);
        double rightZ = -Math.sin(bodyYaw);

        boolean crouching = p.isCrouching();
        float bodyPitch = crouching ? 0.5f : 0.0f;
        float pelvisFwd = crouching ? -4.0f * s : 0.0f;
        float hipUp = 12.0f * s;
        float torsoLen = 10.0f * s;
        float neckLen = 12.0f * s;
        float shoulderUp = hipUp + (float) Math.cos(bodyPitch) * torsoLen;
        float shoulderFwd = pelvisFwd + (float) Math.sin(bodyPitch) * torsoLen;
        float headBaseUp = hipUp + (float) Math.cos(bodyPitch) * neckLen;
        float headBaseFwd = pelvisFwd + (float) Math.sin(bodyPitch) * neckLen;

        float shoulderHalfW = 5.0f * s;
        float hipHalfW = 1.9f * s;
        float armLen = 10.0f * s;
        float legLen = 12.0f * s;

        float walkPos = p.walkAnimation.position(pt);
        float walkSpeed = Math.min(1.0f, p.walkAnimation.speed(pt));
        float rLegX = Mth.cos(walkPos * 0.6662f) * 1.4f * walkSpeed;
        float lLegX = Mth.cos(walkPos * 0.6662f + Mth.PI) * 1.4f * walkSpeed;
        float rArmX = Mth.cos(walkPos * 0.6662f + Mth.PI) * walkSpeed;
        float lArmX = Mth.cos(walkPos * 0.6662f) * walkSpeed;
        if (crouching) { rArmX += 0.4f; lArmX += 0.4f; }
        if (p.isPassenger()) { rLegX = -1.4137f; lLegX = -1.4137f; rArmX -= Mth.PI / 5.0f; lArmX -= Mth.PI / 5.0f; }
        //? if >=26.3 {
        /^float swing = p.getSwingAnimation(pt);
        ^///?} else {
        float swing = p.getAttackAnim(pt);
        //?}
        if (swing > 0.0f) {
            float swingOffset = -Mth.sin(swing * Mth.PI) * 1.6f;
            if (p.getMainArm() == HumanoidArm.RIGHT) rArmX += swingOffset;
            else lArmX += swingOffset;
        }

        double ox = sk.ix, oy = sk.iy, oz = sk.iz;
        emitBone(ox, oy, oz, fwdX, fwdZ, rightX, rightZ, 0, hipUp, pelvisFwd, 0, shoulderUp, shoulderFwd, col, width, throughWalls);
        emitBone(ox, oy, oz, fwdX, fwdZ, rightX, rightZ, 0, shoulderUp, shoulderFwd, 0, headBaseUp, headBaseFwd, col, width, throughWalls);

        double hYaw = Math.toRadians(Mth.rotLerp(pt, p.yHeadRotO, p.yHeadRot));
        double hPitch = Math.toRadians(Mth.lerp(pt, p.xRotO, p.getXRot()));
        double hCos = Math.cos(hPitch);
        Vec3 headBase = new Vec3(ox + fwdX * headBaseFwd, oy + headBaseUp, oz + fwdZ * headBaseFwd);
        GizmoProperties headLine = Gizmos.line(headBase, headBase.add(0, 6.0 * s, 0), col, width);
        Vec3 headCenter = headBase.add(0, 3.5 * s, 0);
        GizmoProperties lookLine = Gizmos.line(headCenter, headCenter.add(-Math.sin(hYaw) * hCos * 0.42, -Math.sin(hPitch) * 0.42, Math.cos(hYaw) * hCos * 0.42), col, width);
        if (throughWalls) { headLine.setAlwaysOnTop(); lookLine.setAlwaysOnTop(); }

        emitBone(ox, oy, oz, fwdX, fwdZ, rightX, rightZ, -shoulderHalfW, shoulderUp, shoulderFwd, shoulderHalfW, shoulderUp, shoulderFwd, col, width, throughWalls);
        emitBone(ox, oy, oz, fwdX, fwdZ, rightX, rightZ, shoulderHalfW, shoulderUp, shoulderFwd, shoulderHalfW, shoulderUp - (float) Math.cos(rArmX) * armLen, shoulderFwd - (float) Math.sin(rArmX) * armLen, col, width, throughWalls);
        emitBone(ox, oy, oz, fwdX, fwdZ, rightX, rightZ, -shoulderHalfW, shoulderUp, shoulderFwd, -shoulderHalfW, shoulderUp - (float) Math.cos(lArmX) * armLen, shoulderFwd - (float) Math.sin(lArmX) * armLen, col, width, throughWalls);
        emitBone(ox, oy, oz, fwdX, fwdZ, rightX, rightZ, -hipHalfW, hipUp, pelvisFwd, hipHalfW, hipUp, pelvisFwd, col, width, throughWalls);
        emitBone(ox, oy, oz, fwdX, fwdZ, rightX, rightZ, hipHalfW, hipUp, pelvisFwd, hipHalfW, hipUp - (float) Math.cos(rLegX) * legLen, pelvisFwd - (float) Math.sin(rLegX) * legLen, col, width, throughWalls);
        emitBone(ox, oy, oz, fwdX, fwdZ, rightX, rightZ, -hipHalfW, hipUp, pelvisFwd, -hipHalfW, hipUp - (float) Math.cos(lLegX) * legLen, pelvisFwd - (float) Math.sin(lLegX) * legLen, col, width, throughWalls);
    }

    private static void emitBone(double ox, double oy, double oz, double fwdX, double fwdZ, double rightX, double rightZ,
                                 float rx1, float y1, float f1, float rx2, float y2, float f2, int col, float width, boolean throughWalls) {
        Vec3 a = new Vec3(ox + rightX * rx1 + fwdX * f1, oy + y1, oz + rightZ * rx1 + fwdZ * f1);
        Vec3 b = new Vec3(ox + rightX * rx2 + fwdX * f2, oy + y2, oz + rightZ * rx2 + fwdZ * f2);
        GizmoProperties gp = Gizmos.line(a, b, col, width);
        if (throughWalls) gp.setAlwaysOnTop();
    }
    *///?} else {
    //? if fabric {
    /*public static void onFabricWorldRender(WorldRenderContext ctx) {
        if (ctx.matrixStack() == null) return;
        renderLevel(
                ctx.camera(),
                ctx.matrixStack().last().pose(),
                ctx.projectionMatrix(),
                ctx.frustum(),
                ctx.tickCounter().getGameTimeDeltaPartialTick(true)
        );
    }
    *///?} elif neoforge {
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        renderLevel(
                event.getCamera(),
                event.getModelViewMatrix(),
                event.getProjectionMatrix(),
                event.getFrustum(),
                event.getPartialTick().getGameTimeDeltaPartialTick(true)
        );
    }
    //?}

    public static void renderLevel(Camera camera, Matrix4f modelViewMatrix, Matrix4f projectionMatrix,
                                   Frustum frustum, float partialTick) {
        if (OreVisionConfig.isKilled()) {
            screenBoxes2D = List.of();
            return;
        }

        ModSettings s = OreVisionConfig.settings();
        if (!s.masterEnabled) {
            screenBoxes2D = List.of();
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || mc.player == null) {
            screenBoxes2D = List.of();
            return;
        }

        Vec3 camPos = camera.getPosition();
        boolean throughWalls = s.depthMode == DepthMode.THROUGH_WALLS;

        Matrix4f viewProj = new Matrix4f(projectionMatrix).mul(modelViewMatrix);
        int guiW = mc.getWindow().getGuiScaledWidth();
        int guiH = mc.getWindow().getGuiScaledHeight();

        // Collect all active render items for this frame (blocks, storage, entities, players)
        List<RenderTarget> boxTargets = new ArrayList<>();
        List<RenderTarget> tracerTargets = new ArrayList<>();
        List<LabelTarget> labelTargets = new ArrayList<>();
        List<SkeletonTarget> skeletonTargets = new ArrayList<>();
        List<ScreenBox2D> projected2D = new ArrayList<>();

        collectBlockTargets(level, s, camPos, boxTargets, tracerTargets, labelTargets);
        collectEntityAndPlayerTargets(mc, level, s, camPos, partialTick, viewProj, guiW, guiH,
                boxTargets, tracerTargets, labelTargets, skeletonTargets, projected2D);

        screenBoxes2D = projected2D.isEmpty() ? List.of() : projected2D;

        if (boxTargets.isEmpty() && tracerTargets.isEmpty() && labelTargets.isEmpty() && skeletonTargets.isEmpty()) return;

        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(modelViewMatrix);
        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);
        PoseStack.Pose pose = poseStack.last();

        MultiBufferSource.BufferSource buffer = mc.renderBuffers().bufferSource();

        // Pass 1: Filled translucent boxes
        if (s.fillOpacity > 0.01f) {
            RenderType quadType = EspRenderTypes.quads(throughWalls);
            VertexConsumer quadVc = null;
            for (RenderTarget t : boxTargets) {
                if (t.mode != BoxRenderMode.FILLED && t.mode != BoxRenderMode.BOTH) continue;
                if (frustum != null && !frustum.isVisible(t.box)) continue;
                if (quadVc == null) quadVc = buffer.getBuffer(quadType);
                EspGeometry.drawFilledBox(quadVc, pose, t.box, t.color, s.fillOpacity);
            }
            if (quadVc != null) {
                flushWithDepthMode(buffer, quadType, throughWalls);
            }
        }

        // Pass 2: Outline / corner boxes + articulated player skeletons
        if (s.outlineOpacity > 0.01f && (!boxTargets.isEmpty() || !skeletonTargets.isEmpty())) {
            RenderType lineType = EspRenderTypes.lines(throughWalls, s.lineWidth);
            VertexConsumer lineVc = null;
            for (RenderTarget t : boxTargets) {
                if (t.mode == BoxRenderMode.FILLED) continue;
                if (frustum != null && !frustum.isVisible(t.box)) continue;
                if (lineVc == null) lineVc = buffer.getBuffer(lineType);
                if (t.mode == BoxRenderMode.CORNER) {
                    EspGeometry.drawCornerBox(lineVc, pose, t.box, t.color, s.outlineOpacity);
                } else {
                    EspGeometry.drawOutlineBox(lineVc, pose, t.box, t.color, s.outlineOpacity);
                }
            }
            for (SkeletonTarget sk : skeletonTargets) {
                if (frustum != null && !frustum.isVisible(sk.box)) continue;
                if (lineVc == null) lineVc = buffer.getBuffer(lineType);
                drawPlayerSkeleton(lineVc, pose, sk, s.outlineOpacity);
            }
            if (lineVc != null) {
                flushWithDepthMode(buffer, lineType, throughWalls);
            }
        }

        // Pass 3: Tracers (bypasses frustum culling so off-screen targets point cleanly)
        if (!tracerTargets.isEmpty()) {
            Vector3f look = camera.getLookVector();
            Vector3f up = camera.getUpVector();
            double ox = camPos.x + look.x * 0.5;
            double oy = camPos.y + look.y * 0.5;
            double oz = camPos.z + look.z * 0.5;
            if (s.tracerOrigin == TracerOrigin.BOTTOM) {
                ox -= up.x * 0.18;
                oy -= up.y * 0.18;
                oz -= up.z * 0.18;
            }

            float tracerWidth = Math.max(1.0f, Math.min(3.5f, s.lineWidth * 0.8f));
            RenderType tracerType = EspRenderTypes.lines(true, tracerWidth);
            VertexConsumer tracerVc = buffer.getBuffer(tracerType);
            for (RenderTarget t : tracerTargets) {
                double tx = (t.box.minX + t.box.maxX) * 0.5;
                double ty = (t.box.minY + t.box.maxY) * 0.5;
                double tz = (t.box.minZ + t.box.maxZ) * 0.5;
                EspGeometry.drawLine(tracerVc, pose, ox, oy, oz, tx, ty, tz, t.color, Math.max(0.4f, s.outlineOpacity * 0.85f));
            }
            flushWithDepthMode(buffer, tracerType, true);
        }

        poseStack.popPose();

        // Pass 4: Floating billboard labels
        if (s.labelsEnabled && !labelTargets.isEmpty()) {
            renderLabels(mc, camera, modelViewMatrix, buffer, s, throughWalls, labelTargets);
        }
    }

    /**
     * RenderStateShard.NO_DEPTH_TEST is a no-op in MC 1.21.1 (skips GL_ALWAYS setup), so when
     * GL_DEPTH_TEST is still enabled after level rendering, X-Ray passes get occluded unless we
     * explicitly disable depth testing and set GL_ALWAYS around the flush.
     */
    private static void flushWithDepthMode(MultiBufferSource.BufferSource buffer, RenderType type, boolean throughWalls) {
        try {
            if (throughWalls) {
                RenderSystem.disableDepthTest();
                RenderSystem.depthFunc(GL11.GL_ALWAYS);
            } else {
                RenderSystem.enableDepthTest();
                RenderSystem.depthFunc(GL11.GL_LEQUAL);
            }
            RenderSystem.depthMask(false);
            buffer.endBatch(type);
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.enableDepthTest();
        }
    }
    //?}

    private static void collectBlockTargets(
            ClientLevel level,
            ModSettings s,
            Vec3 camPos,
            List<RenderTarget> boxTargets,
            List<RenderTarget> tracerTargets,
            List<LabelTarget> labelTargets
    ) {
        int blockLabels = 0;

        if (s.oresEnabled || s.blocksEnabled || s.storageEnabled) {
            for (ScannedBlock sb : BlockScanner.getVoxelResults()) {
                if (sb.category == EspCategory.ORES && !s.oresEnabled) continue;
                if (sb.category == EspCategory.BLOCKS && !s.blocksEnabled) continue;
                if (sb.category == EspCategory.STORAGE && !s.storageEnabled) continue;
                // Instant client-side check so mined blocks disappear immediately
                if (level.getBlockState(sb.pos).getBlock() != sb.block) continue;

                BoxRenderMode mode = sb.styleOverride != null ? sb.styleOverride : s.renderMode;
                RenderTarget rt = new RenderTarget(sb.box, sb.color, mode);
                boxTargets.add(rt);

                if (sb.tracer || (s.tracersEnabled && sb.category != EspCategory.ORES)) {
                    tracerTargets.add(rt);
                }
                if (s.labelsEnabled && sb.label && blockLabels < MAX_BLOCK_LABELS) {
                    double dist = camPos.distanceTo(new Vec3(sb.centerX(), sb.centerY(), sb.centerZ()));
                    String text = sb.block.getName().getString();
                    if (s.showDistance) {
                        text += " " + Math.round(dist) + "m";
                    }
                    labelTargets.add(new LabelTarget(sb.centerX(), sb.y + 1.25, sb.centerZ(), text, List.of(), sb.color));
                    blockLabels++;
                }
            }
        }

        if (s.storageEnabled) {
            java.util.Set<ResourceLocation> itemFilter = OreVisionConfig.storageItemFilter();
            boolean filteringItems = !itemFilter.isEmpty();
            for (ScannedBlock sb : BlockScanner.getStorageResults()) {
                if (level.getBlockState(sb.pos).getBlock() != sb.block) continue;
                if (filteringItems && !StorageItemCache.matchesFilter(sb.pos, itemFilter)) continue;

                BoxRenderMode mode = sb.styleOverride != null ? sb.styleOverride : s.renderMode;
                RenderTarget rt = new RenderTarget(sb.box, sb.color, mode);
                boxTargets.add(rt);

                if (sb.tracer) {
                    tracerTargets.add(rt);
                }
                if (s.labelsEnabled && (sb.label || filteringItems) && blockLabels < MAX_BLOCK_LABELS) {
                    if (StorageItemCache.isDuplicateDoubleChestLabel(sb.pos)) continue;
                    double dist = camPos.distanceTo(new Vec3(sb.centerX(), sb.centerY(), sb.centerZ()));
                    String text = sb.block.getName().getString();
                    if (s.showDistance) {
                        text += " " + Math.round(dist) + "m";
                    }
                    List<String> lines = StorageItemCache.formatItemLines(sb.pos, filteringItems ? itemFilter : null);
                    labelTargets.add(new LabelTarget(sb.centerX(), sb.y + 1.25, sb.centerZ(), text, lines, sb.color));
                    blockLabels++;
                }
            }
        }
    }

    private static void collectEntityAndPlayerTargets(
            Minecraft mc,
            ClientLevel level,
            ModSettings s,
            Vec3 camPos,
            float partialTick,
            Matrix4f viewProj,
            int guiW,
            int guiH,
            List<RenderTarget> boxTargets,
            List<RenderTarget> tracerTargets,
            List<LabelTarget> labelTargets,
            List<SkeletonTarget> skeletonTargets,
            List<ScreenBox2D> projected2D
    ) {
        double maxDistSq = (double) s.entityRange * s.entityRange;
        int entitiesShown = 0;
        int playersShown = 0;

        if (s.entitiesEnabled) {
            for (Entity entity : level.entitiesForRendering()) {
                if (entity instanceof Player) continue;
                if (!entity.isAlive()) continue;

                double ix = Mth.lerp(partialTick, entity.xOld, entity.getX());
                double iy = Mth.lerp(partialTick, entity.yOld, entity.getY());
                double iz = Mth.lerp(partialTick, entity.zOld, entity.getZ());

                double dx = ix - camPos.x;
                double dy = iy - camPos.y;
                double dz = iz - camPos.z;
                double distSq = dx * dx + dy * dy + dz * dz;
                if (distSq > maxDistSq) continue;

                EntityType<?> type = entity.getType();
                ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
                if (id == null) continue;

                TargetEntry entry = OreVisionConfig.entities().get(id);
                if (entry == null || !entry.enabled) continue;

                AABB box = entity.getBoundingBox().move(ix - entity.getX(), iy - entity.getY(), iz - entity.getZ()).inflate(0.02);
                BoxRenderMode mode = entry.styleOverride != null ? entry.styleOverride : s.renderMode;
                RenderTarget rt = new RenderTarget(box, entry.color, mode);
                boxTargets.add(rt);
                entitiesShown++;

                if (entry.tracer || s.entityTracers) {
                    tracerTargets.add(rt);
                }

                if (s.labelsEnabled && (entry.label || s.entityLabels)) {
                    double dist = Math.sqrt(distSq);
                    String name = buildEntityName(entity);
                    StringBuilder sb = new StringBuilder(name);
                    if (s.showDistance) {
                        sb.append(' ').append(Math.round(dist)).append('m');
                    }
                    String sub = null;
                    if (s.entityShowHealth && entity instanceof LivingEntity living) {
                        sub = String.format("%.0f/%.0f HP", living.getHealth(), living.getMaxHealth());
                    }
                    labelTargets.add(new LabelTarget(ix, box.maxY + 0.35, iz, sb.toString(), sub, entry.color));
                }
            }
        }

        if (s.playersEnabled) {
            boolean firstPerson = mc.options.getCameraType().isFirstPerson();
            for (AbstractClientPlayer player : level.players()) {
                if (player == mc.player && (!s.playerShowSelf || firstPerson)) continue;
                if (!player.isAlive()) continue;
                if (!s.playerShowInvisible && player.isInvisible()) continue;

                String username = player.getGameProfile().getName();
                PlayerEntry pEntry = OreVisionConfig.getPlayer(username);
                if (pEntry != null && !pEntry.enabled) continue;

                double ix = Mth.lerp(partialTick, player.xOld, player.getX());
                double iy = Mth.lerp(partialTick, player.yOld, player.getY());
                double iz = Mth.lerp(partialTick, player.zOld, player.getZ());

                double dx = ix - camPos.x;
                double dy = iy - camPos.y;
                double dz = iz - camPos.z;
                double distSq = dx * dx + dy * dy + dz * dz;
                if (distSq > maxDistSq) continue;

                int color = resolvePlayerColor(player, pEntry, s);
                AABB box = player.getBoundingBox().move(ix - player.getX(), iy - player.getY(), iz - player.getZ()).inflate(0.03);
                RenderTarget rt = new RenderTarget(box, color, s.renderMode);
                if (s.playerBoxMode == PlayerBoxMode.BOX_3D) {
                    boxTargets.add(rt);
                } else if (s.playerBoxMode == PlayerBoxMode.BOX_2D) {
                    float hpRatio = Mth.clamp(player.getHealth() / Math.max(1.0f, player.getMaxHealth()), 0.0f, 1.0f);
                    ScreenBox2D b2d = projectBoxToScreen(box, camPos, viewProj, guiW, guiH, color, hpRatio, s.playerShowHealth);
                    if (b2d != null) {
                        projected2D.add(b2d);
                    }
                }
                if (s.playerSkeleton) {
                    skeletonTargets.add(new SkeletonTarget(player, ix, iy, iz, box, color, partialTick));
                }
                playersShown++;

                if (s.playerTracers || (pEntry != null && pEntry.tracer)) {
                    tracerTargets.add(rt);
                }

                boolean showLabel = s.playerLabels && (pEntry == null || pEntry.label);
                if (s.labelsEnabled && showLabel) {
                    double dist = Math.sqrt(distSq);
                    StringBuilder top = new StringBuilder();
                    if (pEntry != null && pEntry.friend) top.append("[F] ");
                    top.append(username);
                    if (s.showDistance) {
                        top.append(' ').append(Math.round(dist)).append('m');
                    }

                    StringBuilder sub = new StringBuilder();
                    if (s.playerShowHealth) {
                        sub.append(String.format("%.0f/%.0f HP", player.getHealth(), player.getMaxHealth()));
                    }
                    if (s.playerShowArmor) {
                        int armor = player.getArmorValue();
                        if (armor > 0) {
                            if (!sub.isEmpty()) sub.append("  ");
                            sub.append("AR ").append(armor);
                        }
                    }
                    if (player.isInvisible()) {
                        if (!sub.isEmpty()) sub.append("  ");
                        sub.append("INVIS");
                    } else if (player.isCrouching()) {
                        if (!sub.isEmpty()) sub.append("  ");
                        sub.append("SNEAK");
                    }
                    labelTargets.add(new LabelTarget(ix, box.maxY + 0.45, iz, top.toString(),
                            sub.isEmpty() ? null : sub.toString(), color));
                }
            }
        }

        BlockScanner.setEntityCount(entitiesShown);
        BlockScanner.setPlayerCount(playersShown);
    }

    private static String buildEntityName(Entity entity) {
        if (entity instanceof ItemEntity itemEntity) {
            ItemStack stack = itemEntity.getItem();
            if (!stack.isEmpty()) {
                String n = stack.getHoverName().getString();
                return stack.getCount() > 1 ? n + " x" + stack.getCount() : n;
            }
        }
        return entity.getName().getString();
    }

    private static int resolvePlayerColor(AbstractClientPlayer player, PlayerEntry entry, ModSettings s) {
        if (entry != null && entry.color != 0) {
            return (entry.color & 0xFFFFFF) | ((entry.color >>> 24) == 0 ? 0xFF000000 : (entry.color & 0xFF000000));
        }
        if (entry != null && entry.friend) {
            return s.playerFriendColor;
        }
        if (s.playerUseSneakColor && player.isCrouching()) {
            return s.playerSneakColor;
        }
        return switch (s.playerColorMode) {
            case HEALTH -> ColorUtil.healthColor(player.getHealth() / Math.max(1.0f, player.getMaxHealth()));
            case TEAM -> {
                Team team = player.getTeam();
                //? if >=26.3 {
                /*if (team != null && team.getColor().isPresent()) {
                    yield 0xFF000000 | team.getColor().get().rgb();
                }
                *///?} else {
                if (team != null && team.getColor() != null && team.getColor().getColor() != null) {
                    yield 0xFF000000 | team.getColor().getColor();
                }
                //?}
                yield s.playerDefaultColor;
            }
            case CUSTOM -> s.playerDefaultColor;
        };
    }

    //? if <26.1 {
    private static void renderLabels(
            Minecraft mc,
            Camera camera,
            Matrix4f modelViewMatrix,
            MultiBufferSource.BufferSource buffer,
            ModSettings s,
            boolean throughWalls,
            List<LabelTarget> labels
    ) {
        Font font = mc.font;
        Vec3 camPos = camera.getPosition();
        Font.DisplayMode displayMode = throughWalls ? Font.DisplayMode.SEE_THROUGH : Font.DisplayMode.NORMAL;

        PoseStack poseStack = new PoseStack();
        poseStack.mulPose(modelViewMatrix);

        for (LabelTarget label : labels) {
            double rx = label.x - camPos.x;
            double ry = label.y - camPos.y;
            double rz = label.z - camPos.z;
            double dist = Math.sqrt(rx * rx + ry * ry + rz * rz);
            if (dist < 0.5) continue;

            float scale = (float) (0.022f * s.labelScale * Math.max(0.75, Math.min(3.5, dist * 0.14)));

            poseStack.pushPose();
            poseStack.translate(rx, ry, rz);
            poseStack.mulPose(camera.rotation());
            poseStack.scale(scale, -scale, scale);

            Matrix4f mat = poseStack.last().pose();
            int bg = 0xAA0B101B;

            int lineCount = label.lines.size();
            float startY = -lineCount * 10.0f;

            float topX = -font.width(label.text) * 0.5f;
            font.drawInBatch(label.text, topX, startY, label.color | 0xFF000000, false, mat, buffer, displayMode, bg, LightTexture.FULL_BRIGHT);

            for (int i = 0; i < lineCount; i++) {
                String line = label.lines.get(i);
                float subX = -font.width(line) * 0.5f;
                font.drawInBatch(line, subX, startY + (i + 1) * 10.0f, 0xFFE2E8F0, false, mat, buffer, displayMode, bg, LightTexture.FULL_BRIGHT);
            }

            poseStack.popPose();
        }

        try {
            if (throughWalls) {
                RenderSystem.disableDepthTest();
                RenderSystem.depthFunc(GL11.GL_ALWAYS);
            } else {
                RenderSystem.enableDepthTest();
                RenderSystem.depthFunc(GL11.GL_LEQUAL);
            }
            RenderSystem.depthMask(false);
            buffer.endBatch();
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.enableDepthTest();
        }
    }
    //?}

    private static ScreenBox2D projectBoxToScreen(
            AABB box, Vec3 camPos, Matrix4f viewProj, int guiW, int guiH,
            int color, float hpRatio, boolean showHpBar
    ) {
        double[] xs = {box.minX, box.maxX};
        double[] ys = {box.minY, box.maxY};
        double[] zs = {box.minZ, box.maxZ};

        float minX = Float.POSITIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        int visibleCorners = 0;

        Vector4f clip = new Vector4f();
        for (double x : xs) {
            for (double y : ys) {
                for (double z : zs) {
                    clip.set((float) (x - camPos.x), (float) (y - camPos.y), (float) (z - camPos.z), 1.0f);
                    clip.mul(viewProj);
                    if (clip.w <= 0.05f) continue;

                    float ndcX = clip.x / clip.w;
                    float ndcY = clip.y / clip.w;
                    float sx = (ndcX * 0.5f + 0.5f) * guiW;
                    float sy = (1.0f - (ndcY * 0.5f + 0.5f)) * guiH;
                    if (sx < minX) minX = sx;
                    if (sx > maxX) maxX = sx;
                    if (sy < minY) minY = sy;
                    if (sy > maxY) maxY = sy;
                    visibleCorners++;
                }
            }
        }

        if (visibleCorners < 4) return null;
        if (maxX < -4.0f || minX > guiW + 4.0f || maxY < -4.0f || minY > guiH + 4.0f) return null;
        if (maxX - minX < 2.0f || maxY - minY < 2.0f || maxX - minX > guiW * 1.6f) return null;

        return new ScreenBox2D(minX, minY, maxX, maxY, color, hpRatio, showHpBar);
    }

    //? if <26.1 {
    /**
     * Draws an articulated player skeleton computed directly from HumanoidModel joint dimensions
     * and interpolated pose/animation state, so it works even for players occluded behind walls.
     */
    private static void drawPlayerSkeleton(VertexConsumer vc, PoseStack.Pose pose, SkeletonTarget sk, float alphaScale) {
        AbstractClientPlayer p = sk.player;
        float pt = sk.partialTick;
        float s = 0.9375f / 16.0f;

        double bodyYaw = Math.toRadians(Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot));
        double fwdX = -Math.sin(bodyYaw);
        double fwdZ = Math.cos(bodyYaw);
        double rightX = -Math.cos(bodyYaw);
        double rightZ = -Math.sin(bodyYaw);

        boolean crouching = p.isCrouching();
        float bodyPitch = crouching ? 0.5f : 0.0f;
        float pelvisFwd = crouching ? -4.0f * s : 0.0f;
        float hipUp = 12.0f * s;
        float torsoLen = 10.0f * s;
        float neckLen = 12.0f * s;
        float shoulderUp = hipUp + (float) Math.cos(bodyPitch) * torsoLen;
        float shoulderFwd = pelvisFwd + (float) Math.sin(bodyPitch) * torsoLen;
        float headBaseUp = hipUp + (float) Math.cos(bodyPitch) * neckLen;
        float headBaseFwd = pelvisFwd + (float) Math.sin(bodyPitch) * neckLen;

        float shoulderHalfW = 5.0f * s;
        float hipHalfW = 1.9f * s;
        float armLen = 10.0f * s;
        float legLen = 12.0f * s;

        float walkPos = p.walkAnimation.position(pt);
        float walkSpeed = Math.min(1.0f, p.walkAnimation.speed(pt));
        float rLegX = Mth.cos(walkPos * 0.6662f) * 1.4f * walkSpeed;
        float lLegX = Mth.cos(walkPos * 0.6662f + Mth.PI) * 1.4f * walkSpeed;
        float rArmX = Mth.cos(walkPos * 0.6662f + Mth.PI) * walkSpeed;
        float lArmX = Mth.cos(walkPos * 0.6662f) * walkSpeed;

        if (crouching) {
            rArmX += 0.4f;
            lArmX += 0.4f;
        }
        if (p.isPassenger()) {
            rLegX = -1.4137f;
            lLegX = -1.4137f;
            rArmX -= Mth.PI / 5.0f;
            lArmX -= Mth.PI / 5.0f;
        }

        float swing = p.getAttackAnim(pt);
        if (swing > 0.0f) {
            float swingOffset = -Mth.sin(swing * Mth.PI) * 1.6f;
            if (p.getMainArm() == HumanoidArm.RIGHT) rArmX += swingOffset;
            else lArmX += swingOffset;
        }

        double ox = sk.ix, oy = sk.iy, oz = sk.iz;
        int col = sk.color;

        // Spine & neck
        bone(vc, pose, ox, oy, oz, fwdX, fwdZ, rightX, rightZ, 0, hipUp, pelvisFwd, 0, shoulderUp, shoulderFwd, col, alphaScale);
        bone(vc, pose, ox, oy, oz, fwdX, fwdZ, rightX, rightZ, 0, shoulderUp, shoulderFwd, 0, headBaseUp, headBaseFwd, col, alphaScale);

        // Head stem + short forward look ray
        double hYaw = Math.toRadians(Mth.rotLerp(pt, p.yHeadRotO, p.yHeadRot));
        double hPitch = Math.toRadians(Mth.lerp(pt, p.xRotO, p.getXRot()));
        double hCos = Math.cos(hPitch);
        double lookX = -Math.sin(hYaw) * hCos;
        double lookY = -Math.sin(hPitch);
        double lookZ = Math.cos(hYaw) * hCos;

        double hbx = ox + fwdX * headBaseFwd;
        double hby = oy + headBaseUp;
        double hbz = oz + fwdZ * headBaseFwd;
        double headLen = 6.0 * s;
        EspGeometry.drawLine(vc, pose, hbx, hby, hbz, hbx, hby + headLen, hbz, col, alphaScale);
        double hcx = hbx;
        double hcy = hby + 3.5 * s;
        double hcz = hbz;
        EspGeometry.drawLine(vc, pose, hcx, hcy, hcz, hcx + lookX * 0.42, hcy + lookY * 0.42, hcz + lookZ * 0.42, col, alphaScale);

        // Shoulders crossbar + arms
        bone(vc, pose, ox, oy, oz, fwdX, fwdZ, rightX, rightZ,
                -shoulderHalfW, shoulderUp, shoulderFwd, shoulderHalfW, shoulderUp, shoulderFwd, col, alphaScale);
        bone(vc, pose, ox, oy, oz, fwdX, fwdZ, rightX, rightZ,
                shoulderHalfW, shoulderUp, shoulderFwd,
                shoulderHalfW, shoulderUp - (float) Math.cos(rArmX) * armLen, shoulderFwd - (float) Math.sin(rArmX) * armLen, col, alphaScale);
        bone(vc, pose, ox, oy, oz, fwdX, fwdZ, rightX, rightZ,
                -shoulderHalfW, shoulderUp, shoulderFwd,
                -shoulderHalfW, shoulderUp - (float) Math.cos(lArmX) * armLen, shoulderFwd - (float) Math.sin(lArmX) * armLen, col, alphaScale);

        // Hips crossbar + legs
        bone(vc, pose, ox, oy, oz, fwdX, fwdZ, rightX, rightZ,
                -hipHalfW, hipUp, pelvisFwd, hipHalfW, hipUp, pelvisFwd, col, alphaScale);
        bone(vc, pose, ox, oy, oz, fwdX, fwdZ, rightX, rightZ,
                hipHalfW, hipUp, pelvisFwd,
                hipHalfW, hipUp - (float) Math.cos(rLegX) * legLen, pelvisFwd - (float) Math.sin(rLegX) * legLen, col, alphaScale);
        bone(vc, pose, ox, oy, oz, fwdX, fwdZ, rightX, rightZ,
                -hipHalfW, hipUp, pelvisFwd,
                -hipHalfW, hipUp - (float) Math.cos(lLegX) * legLen, pelvisFwd - (float) Math.sin(lLegX) * legLen, col, alphaScale);
    }

    private static void bone(
            VertexConsumer vc, PoseStack.Pose pose,
            double ox, double oy, double oz,
            double fwdX, double fwdZ, double rightX, double rightZ,
            float r1, float u1, float f1,
            float r2, float u2, float f2,
            int col, float alphaScale
    ) {
        EspGeometry.drawLine(
                vc, pose,
                ox + rightX * r1 + fwdX * f1, oy + u1, oz + rightZ * r1 + fwdZ * f1,
                ox + rightX * r2 + fwdX * f2, oy + u2, oz + rightZ * r2 + fwdZ * f2,
                col, alphaScale
        );
    }
    //?}

    private record RenderTarget(AABB box, int color, BoxRenderMode mode) {
    }

    private record LabelTarget(double x, double y, double z, String text, List<String> lines, int color) {
        LabelTarget(double x, double y, double z, String text, String subtext, int color) {
            this(x, y, z, text, subtext != null ? List.of(subtext) : List.of(), color);
        }
    }

    private record SkeletonTarget(AbstractClientPlayer player, double ix, double iy, double iz, AABB box, int color, float partialTick) {
    }

    public record ScreenBox2D(float x1, float y1, float x2, float y2, int color, float hpRatio, boolean showHpBar) {
    }
}
