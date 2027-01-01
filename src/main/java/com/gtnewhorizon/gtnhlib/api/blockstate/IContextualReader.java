package com.gtnewhorizon.gtnhlib.api.blockstate;

import java.util.function.Function;

import net.minecraft.world.IBlockAccess;

/**
 * An {@code IContextualReader} reads the value of a {@link ContextualProperty} from the surroundings or the tile entity
 * of a block.
 */
@FunctionalInterface
public interface IContextualReader<T> {

    /**
     * Returns a value of the property. Null isn't a value. {@link BlockStates#getValue} throws an
     * {@link IllegalStateException} for null or a value that the property doesn't list. A renderer can call this on
     * another thread, with an {@code access} that isn't a {@link net.minecraft.world.World}.
     *
     * @param state the {@code BlockState} at the position
     */
    T read(IBlockAccess access, int x, int y, int z, BlockState state);

    /**
     * Returns a reader for a value that depends only on the {@code BlockState}. An item doesn't have a position, so
     * this reader computes the value for an item, and any other reader leaves the default value:
     *
     * <pre>
     * ContextualProperty.ofBoolean("lit", false, IContextualReader.ofState(state -&gt; state.getMetadata() != 0));
     * </pre>
     */
    static <T> IContextualReader<T> ofState(Function<BlockState, T> reader) {
        return new StateReader<>(reader);
    }
}
