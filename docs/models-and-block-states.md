# Models and block states

Use the JSON block models of modern Minecraft in 1.7.10. You need no rendering code for most blocks.

## Give a block a JSON model

**1. Tell GTNHLib to read your mod's files.** Do it on the client, in `preInit` or `init`:

```java
BlockModels.registerModid("mymod");
```

If you forget this line, your models and textures are ignored.

**2. Write the block state file.** Its name is the registry name of the block:
`assets/mymod/blockstates/my_block.json`

```json
{
  "variants": {
    "": { "model": "mymod:block/my_block" }
  }
}
```

**3. Write the model.** `assets/mymod/models/block/my_block.json`

```json
{
  "parent": "block/cube_all",
  "textures": { "all": "mymod:block/my_block" }
}
```

**4. Add the texture.** `assets/mymod/textures/block/my_block.png`

That is all. The block and its item now use the model.

The format is the one of modern Minecraft, so tools such as [Blockbench](https://www.blockbench.net/) and the
[Minecraft Wiki](https://minecraft.wiki/w/Model) can help you. These parts work:

- `variants` and `multipart`, with random models (`weight`)
- rotation (`x`, `y`) and `uvlock`
- the common vanilla parents: `cube_all`, `slab`, `stairs`, `door_bottom_left`, `fence_post`…
- see-through textures, with `"render_type": "translucent"` in the model

## Use another model when the block changes

The block state file picks a model from the **properties** of the block, such as `facing` or `running`.

**With metadata only.** You need no Java code. Use the `meta` property:

```json
{
  "variants": {
    "meta=0": { "model": "mymod:block/lamp_off" },
    "meta=1": { "model": "mymod:block/lamp_on" }
  }
}
```

**With named properties.** Declare them in your block:

```java
public class BlockMachine extends Block implements IBlockWithProperties {

    public static final MetaProperty<ForgeDirection> FACING = MetaProperty.ofEnum(
            "facing",
            0b0011,
            ForgeDirection.NORTH,
            ForgeDirection.EAST,
            ForgeDirection.SOUTH,
            ForgeDirection.WEST);

    public static final ContextualProperty<Boolean> RUNNING = ContextualProperty.ofBoolean(
            "running",
            false,
            (access, x, y, z, state) -> access.getTileEntity(x, y, z) instanceof TileMachine tile && tile.isRunning());

    public BlockMachine() {
        super(Material.rock);
    }

    @Override
    public void defineProperties(PropertyDefinition.Builder properties) {
        properties.add(FACING, RUNNING);
    }
}
```

```json
{
  "variants": {
    "facing=north,running=false": { "model": "mymod:block/machine" },
    "facing=north,running=true": { "model": "mymod:block/machine_on" },
    "facing=east,running=false": { "model": "mymod:block/machine", "y": 90 }
  }
}
```

(And so on for the other values.)

### Which property type to choose

| Type                 | Where the value is                              | Choose it when                                    |
|----------------------|-------------------------------------------------|---------------------------------------------------|
| `MetaProperty`       | In the metadata                                 | The value fits in the 4 bits of metadata          |
| `ContextualProperty` | Nowhere: your code computes it each time        | It depends on the tile entity or on nearby blocks |
| `SavedProperty`      | In the world, next to the metadata              | You need more room than the metadata gives        |

- In `MetaProperty`, the binary number says which bits to use. `0b0011` is the two lowest bits, so four values.
- `SavedProperty` needs the Palettized mod. Without it, the game stops at startup.
- The code of a `ContextualProperty` can run on another thread. It must only read the world. When the value changes and
  the block does not, call `world.markBlockForUpdate(x, y, z)` to draw it again.

### Choose the look of the item

The item has no position in the world, so it uses the default value of each `ContextualProperty` and `SavedProperty`. To
show something else in the inventory, add this in `defineProperties`:

```java
properties.addItemReader((stack, state) -> state.with(FACING, ForgeDirection.EAST));
```

## Read and change a property

```java
ForgeDirection facing = BlockStates.getValue(world, x, y, z, BlockMachine.FACING);
BlockStates.setValue(world, x, y, z, BlockMachine.FACING, ForgeDirection.EAST, 3);
```

The last number is the same as in `world.setBlock`: 3 updates the neighbors and the clients.

You cannot set a `ContextualProperty`.

**For vanilla blocks**, the properties are ready to use in `VanillaProperties`.

**For a block from another mod**, declare the properties yourself in `preInit`:
`BlockStates.defineProperties(block, properties -> properties.add(...))`.

## Color a model

A face with a `tintindex` in the JSON model gets its color from your code. Implement `IBlockColor` on the block:

```java
@Override
public int colorMultiplier(IBlockAccess world, int x, int y, int z, int tintIndex) {
    return tintIndex == 0 ? 0xFF0000 : -1; // -1 keeps the normal color
}

@Override
public int colorMultiplier(ItemStack stack, int tintIndex) {
    return tintIndex == 0 ? 0xFF0000 : -1;
}
```

For a block that is not yours, use `BlockModels.registerBlockColors(handler, block)`.

## Use a model for an item

Blocks do this on their own. For another item, call this on the client, in `init`:

```java
BlockModels.registerItemModel(item, "mymod:item/wand");
```

## The model does not show

1. Check that you call `registerModid`.
2. Check that the block state file has the registry name of the block.
3. Look for errors in the log. To get more details, set `enableModelDebugLogs=true` in `config/gtnhlib.cfg`.
