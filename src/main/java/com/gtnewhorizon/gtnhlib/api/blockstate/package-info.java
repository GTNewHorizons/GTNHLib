/**
 * This package adds block properties. A block lists named properties such as {@code facing}, and other code reads and
 * sets the values by position:
 *
 * <pre>
 * public class BlockMachine extends Block implements IBlockWithProperties {
 *
 *     public static final MetaProperty&lt;ForgeDirection&gt; FACING = MetaProperty
 *             .ofEnum("facing", 0b0011, NORTH, EAST, SOUTH, WEST);
 *
 *     &#64;Override
 *     public void defineProperties(PropertyDefinition.Builder properties) {
 *         properties.add(FACING);
 *     }
 * }
 *
 * ForgeDirection facing = BlockStates.getValue(world, x, y, z, BlockMachine.FACING);
 * BlockStates.setValue(world, x, y, z, BlockMachine.FACING, ForgeDirection.NORTH, 3);
 * </pre>
 *
 * You can't give properties to air.
 *
 * <p>
 * The main classes:
 * <ul>
 * <li>{@link BlockProperty} has the three kinds of properties. A {@link MetaProperty} and a {@link ContextualProperty}
 * need only GTNHLib. A {@link SavedProperty} needs
 * <a href="https://github.com/GTNewHorizons/Palettized">Palettized</a>.</li>
 * <li>{@link IBlockWithProperties} gives a block its properties.</li>
 * <li>{@link BlockStates} reads and changes the values in a world.</li>
 * <li>{@link ContextualState} has the values of each kind of property, for an item or a block in a world.</li>
 * <li>{@link BlockState} is one combination of a block, the metadata, and a value for each {@link SavedProperty}.</li>
 * <li>{@link PaletteQueries} checks which blocks a loaded section has, and counts them.</li>
 * </ul>
 */
@ParametersAreNonnullByDefault
package com.gtnewhorizon.gtnhlib.api.blockstate;

import javax.annotation.ParametersAreNonnullByDefault;
