# Model API

🌐 **Languages:** [English](models.md) | [Українська](models_uk.md)

In general, it is designed to mimic the latest version.

### Intentional deviations
None (for now).

### Former deviations
Texture references are no longer assumed to be the same as 7.10 locations.
Instead, they are resolved from `assets/namespace/textures` like modern
does. This also means you can now use *any* texture in your ISBRH, and
GTNHLib will inject it into the block atlas. Please use this power responsibly.

Resource packs can now replace most blocks, similarly to modern.
Note that this primarily works on blocks with ISBRHS - if the block
has a TESR registered in code, that should result in *both* the model and
the TESR rendering.

## Examples
### BlockColor
Use to color to TintIndex
<p>
Example: using BlockColor register

<pre>
BlockColor.registerBlockColors(new IBlockColor() {

    &#64;Override
    public int colorMultiplier(IBlockAccess world, int x, int y, int z, int tintIndex) {
        // Return red for main layer, green for secondary
        return tintIndex == 0 ? 0xFF0000 : 0x00FF00;
    }

    &#64;Override
    public int colorMultiplier(ItemStack stack, int tintIndex) {
        // Return blue for main layer, yellow for secondary
        return tintIndex == 0 ? 0x0000FF : 0xFFFF00;
    }
}, ModBlocks.MY_CUSTOM_BLOCK);
</pre>

Example: implement IBlockColor directly in a block
<pre>
public class BlockTestTint extends Block implements IBlockColor {

   public BlockTestTint() {
       super(Material.wood);
   }

   &#64;Override
   public int colorMultiplier(IBlockAccess world, int x, int y, int z, int tintIndex) {
       return switch(tintIndex) {
           case 0 -> 0xFF0000; // red
           case 1 -> 0x00FF00; // green
           case 2 -> 0x0000FF; // blue
           case 3 -> 0xFFFF00; // yellow
           case 4 -> 0xFF00FF; // magenta
           case 5 -> 0x00FFFF; // cyan
           default -> 0xFFFFFF; // white
       };
   }

   &#64;Override
   public int colorMultiplier(ItemStack stack, int tintIndex) {
       return colorMultiplier(null, 0, 0, 0, tintIndex);
   }
}
</pre>

### BlockState Api

A blockstate JSON selects models by the names and values of the block's properties. The property types are in
`com.gtnewhorizon.gtnhlib.api.blockstate`:

- a `MetaProperty` is stored in the metadata
- a `SavedProperty` is saved in the world separately from the metadata. A `SavedProperty` needs Palettized
- a `ContextualProperty` is computed from the surroundings or the tile entity

`meta` is the metadata of the block, unless the block defines a property with that name.

#### 1. Property definition

<pre>
public class BlockMachine extends Block implements IBlockWithProperties {

    public static final MetaProperty&lt;ForgeDirection&gt; FACING = MetaProperty
            .ofEnum("facing", 0b0011, NORTH, EAST, SOUTH, WEST);
    public static final ContextualProperty&lt;Boolean&gt; RUNNING = ContextualProperty.ofBoolean(
            "running",
            false,
            (access, x, y, z, state) -&gt; access.getTileEntity(x, y, z) instanceof TileMachine tile && tile.isRunning());

    &#64;Override
    public void defineProperties(PropertyDefinition.Builder properties) {
        properties.add(FACING, RUNNING);
    }
}
</pre>

A renderer can call the reader of a `ContextualProperty` on another thread. When the value changes without a block
update, call `World.markBlockForUpdate()` so the chunk is drawn again.

#### 2. Item values

The item uses the metadata that the item places, and the default value of each `SavedProperty` and
`ContextualProperty`. To change the values, add an item reader in `defineProperties()`:

<pre>
properties.addItemReader((stack, state) -&gt; state.with(FACING, EAST));
</pre>

#### 3. Blockstate JSON

<pre>
{
  "variants": {
    "facing=north": { "model": "modid:block/machine_north" },
    "facing=south": { "model": "modid:block/machine_south" },
    "facing=west":  { "model": "modid:block/machine_west" },
    "facing=east":  { "model": "modid:block/machine_east" }
  }
}
</pre>

### TODO
- Add smooth shading to ModelISBRH.
- Add face culling to models.
- Implement UV locking.
