# Blocks

Add one of these interfaces to your block or item to give it a feature vanilla 1.7.10 does not have. All are in
`com.gtnewhorizon.gtnhlib.api`.

| I want to…                                        | Interface                   | On    |
|---------------------------------------------------|-----------------------------|-------|
| Put my plant in a flower pot                      | `IFlowerPottable`           | Block |
| Change the sound with the metadata or tile entity | `IBlockWithCustomSound`     | Block |
| Show the real shape when the player looks at it   | `IBlockWithOutlineShape`    | Block |
| Climb my block on some sides only                 | `IBlockClimbableFromSide`   | Block |
| Draw a see-through item in 3D                     | `ITranslucentItem`          | Item  |
| Let jukeboxes from other mods play my record      | `MusicRecordMetadataProvider` | Item |

For JSON models and block states, see [Models and block states](models-and-block-states.md).

## Flower pots

Adding the interface is enough for a simple plant:

```java
public class BlockMyFlower extends BlockBush implements IFlowerPottable {}
```

To allow only some variants, override `isFlowerPottable(int meta)`.

## Sound that depends on the block's state

```java
@Override
public Block.SoundType getSound(World world, int x, int y, int z) {
    return world.getBlockMetadata(x, y, z) == 0 ? Block.soundTypeStone : Block.soundTypeWood;
}
```

The server calls this method too, so do not use client-only code in it.

## Selection outline

By default, `IBlockWithOutlineShape` uses the collision boxes of your block. The black outline and the clickable area
then follow them.

For another shape, build it **once** and return it. The game asks for it many times per second.

```java
private static final OutlineShape SHAPE = OutlineShape.of(
        AxisAlignedBB.getBoundingBox(0, 0, 0, 1, 0.25, 1),
        AxisAlignedBB.getBoundingBox(0.25, 0.25, 0.25, 0.75, 1, 0.75));

@Override
public OutlineShape getOutlineShape(World world, int x, int y, int z) {
    return SHAPE;
}
```

## Leaves that decay faster

The vanilla check is slow. In your leaf block, after the usual checks of `updateTick`, call:

```java
BFSLeafDecay.handleDecayChecked(this, world, x, y, z, meta, 4);
```

The last number is the distance to a log, up to 7. The leaf decays if no log is that close.

## Warn before a world is converted

If your update changes old worlds for good, warn the player first. Write an `IWorldConversionWarning`, then register it
with `WorldConversionWarningManager.register("mymod", warning)`. When `shouldShow()` returns `true`, the player can
cancel or continue.
