package com.reggarf.mods.orevision.scanner;

import com.reggarf.mods.orevision.config.EspCategory;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

import org.jetbrains.annotations.Nullable;

public final class ScannedBlock {
    public final int x;
    public final int y;
    public final int z;
    public final Block block;
    public final EspCategory category;
    public final int color;
    public final boolean tracer;
    public final boolean label;
    @Nullable
    public final BoxRenderMode styleOverride;
    public final AABB box;
    public final BlockPos pos;

    public ScannedBlock(
            int x, int y, int z,
            Block block,
            EspCategory category,
            int color,
            boolean tracer,
            boolean label,
            @Nullable BoxRenderMode styleOverride
    ) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.block = block;
        this.category = category;
        this.color = color;
        this.tracer = tracer;
        this.label = label;
        this.styleOverride = styleOverride;
        this.pos = new BlockPos(x, y, z);
        this.box = new AABB(x, y, z, x + 1.0, y + 1.0, z + 1.0).inflate(0.002);
    }

    public double centerX() {
        return x + 0.5;
    }

    public double centerY() {
        return y + 0.5;
    }

    public double centerZ() {
        return z + 0.5;
    }
}
