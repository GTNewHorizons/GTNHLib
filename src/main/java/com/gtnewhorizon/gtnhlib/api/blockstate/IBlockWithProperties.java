package com.gtnewhorizon.gtnhlib.api.blockstate;

/**
 * A block class implements {@code IBlockWithProperties} to give the block properties:
 *
 * <pre>
 * 
 * &#64;Override
 * public void defineProperties(PropertyDefinition.Builder properties) {
 *     properties.add(FACING, LIT);
 * }
 * </pre>
 *
 * For a block of another mod, call {@link BlockStates#defineProperties}.
 */
public interface IBlockWithProperties {

    /**
     * Adds the properties of the block to {@code properties}. {@link BlockStates} calls this once, before mod loading
     * completes.
     */
    void defineProperties(PropertyDefinition.Builder properties);
}
