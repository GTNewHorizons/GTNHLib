package com.gtnewhorizon.gtnhlib.client.model;

import java.util.Random;
import java.util.function.Supplier;

import net.minecraft.world.IBlockAccess;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStates;
import com.gtnewhorizon.gtnhlib.api.blockstate.ContextualState;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuadViewMutable;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing;

public class WorldContext implements BakedModelQuadContext.World {

    public IBlockAccess world;
    public int x, y, z;
    public ContextualState contextualState;
    public ModelQuadFacing quadFacing;
    public Random random;
    public Supplier<ModelQuadViewMutable> quadPool;

    public void reset() {
        this.world = null;
        this.contextualState = null;
        this.quadFacing = null;
        this.random = null;
        this.quadPool = null;
    }

    public void set(IBlockAccess world, int x, int y, int z, Random random) {
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        this.contextualState = BlockStates.getContextualState(world, x, y, z);
        this.random = random;
        seedRNG(x, y, z);
    }

    /// Don't ask me why the magic numbers work, because I don't know. Something something hash function...
    public void seedRNG(int x, int y, int z) {
        long h = x * 3129871L ^ y * 116129781L ^ z;
        h = h * h * 42317861L + h * 11L;
        random.setSeed(h ^ (h >>> 16));
    }

    @Override
    public IBlockAccess getWorld() {
        return world;
    }

    @Override
    public int getX() {
        return x;
    }

    @Override
    public int getY() {
        return y;
    }

    @Override
    public int getZ() {
        return z;
    }

    @Override
    public ContextualState getContextualState() {
        return contextualState;
    }

    @Override
    public ModelQuadFacing getQuadFacing() {
        return quadFacing;
    }

    @Override
    public Random getRandom() {
        return random;
    }

    @Override
    public @Nullable Supplier<ModelQuadViewMutable> getQuadPool() {
        return quadPool;
    }

}
