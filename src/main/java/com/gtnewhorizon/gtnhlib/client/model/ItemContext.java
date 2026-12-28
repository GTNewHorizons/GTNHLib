package com.gtnewhorizon.gtnhlib.client.model;

import java.util.Random;
import java.util.function.Supplier;

import net.minecraft.item.ItemStack;

import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.api.blockstate.BlockStates;
import com.gtnewhorizon.gtnhlib.api.blockstate.ContextualState;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.ModelQuadViewMutable;
import com.gtnewhorizon.gtnhlib.client.renderer.cel.model.quad.properties.ModelQuadFacing;

public class ItemContext implements BakedModelQuadContext.Item {

    public ItemStack stack;
    public ContextualState contextualState;
    public ModelQuadFacing quadFacing;
    public Random random;
    public Supplier<ModelQuadViewMutable> quadPool;

    public void reset() {
        stack = null;
        contextualState = null;
        quadFacing = null;
        random = null;
        this.quadPool = null;
    }

    public void set(ItemStack stack, Random random) {
        this.stack = stack;
        this.contextualState = BlockStates.getContextualState(stack);
        this.random = random;
        // I mean, I *could* pack 0, 0, 0. But that seems like a waste when I know the answer...
        this.random.setSeed(0);
    }

    @Override
    public ItemStack getItemStack() {
        return stack;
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
