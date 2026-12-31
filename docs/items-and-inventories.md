# Items and inventories

Move items between any two inventories, and use items safely as map keys.

## Move items

`ItemTransfer` moves items from one block to another. You do not need to know what the other block is. It works with
vanilla inventories, blocks that use the interfaces below, CoFH item ducts and MineFactory Reloaded deep storage units.

```java
ItemTransfer transfer = new ItemTransfer();
transfer.push(this, side, neighborTile); // or pull(this, side, neighborTile)
int moved = transfer.transfer();
```

By default, it moves one stack of up to 64 items. Change it before you call `transfer()`:

| Method                              | What it does                             |
|-------------------------------------|------------------------------------------|
| `setStacksToTransfer(4)`            | Moves up to 4 stacks                     |
| `setMaxItemsPerTransfer(16)`        | Moves up to 16 items per stack           |
| `setFilter(stack -> ...)`           | Moves only the items you accept          |
| `setSourceSlots(0, 1)`, `setSinkSlots(...)` | Uses only these slots            |
| `setRejectedStacks(stack -> ...)`   | Gives you items that could not go in or return |

**Set `setRejectedStacks` if losing items is a problem.** In rare cases, the target refuses an item and the source does
not take it back. Without this handler, the item is lost.

## Let other blocks move your items

If your block implements `IInventory`, you have nothing to do.

If its storage does not work with slots, provide these interfaces through a [capability](#capabilities):

- `ItemSource`: others can take items from you.
- `ItemSink`: others can give you items.
- `ItemIO`: both.

## Capabilities

A capability lets a block offer an interface without implementing it. The answer can depend on the side.

```java
public class MyTile extends TileEntity implements CapabilityProvider {

    private final ItemSink input = new InventoryItemSink(inventory, ForgeDirection.UNKNOWN);

    @Override
    public <T> T getCapability(Class<T> capability, ForgeDirection side) {
        if (capability == ItemSink.class && side == ForgeDirection.UP) {
            return capability.cast(input);
        }
        return null;
    }
}
```

To read one, do not use `instanceof`. Ask for it:

```java
ItemSink sink = Capabilities.getCapability(tile, ItemSink.class, side);
```

It also finds blocks that implement the interface directly.

Do not use capabilities for common interfaces such as `IFluidHandler`. Other mods look for those with `instanceof` and
would not find yours.

## Use an item as a map key

`ItemStack` does not work as a key in a `HashMap`: two equal stacks count as different. Use one of these:

| You need                                             | Use                        |
|------------------------------------------------------|----------------------------|
| A map with items as keys, with support for "any damage" (wildcard) | `ItemStackMap<T>` |
| A key for your own map or set                        | `ItemId.create(stack)`     |

```java
ItemStackMap<Integer> prices = new ItemStackMap<>();
prices.put(new ItemStack(Blocks.wool, 1, OreDictionary.WILDCARD_VALUE), 10); // all wool colors
int price = prices.get(new ItemStack(Blocks.wool, 1, 5)); // 10
```

`ItemStackMap` ignores NBT. To compare it too, use `new ItemStackMap<>(true)`.

`ItemId` compares the item, its damage and its NBT, but not the stack size. To ignore NBT, use
`ItemId.createWithoutNBT(stack)`.

## Read and write item NBT

`ItemStackNBT` does the null checks for you. It creates the tag when you write and returns a default when it is missing.

```java
ItemStackNBT.setInteger(stack, "charge", 100);
int charge = ItemStackNBT.getInteger(stack, "charge");
```

## Smaller helpers

| Class                      | Use it to                                                                 |
|----------------------------|---------------------------------------------------------------------------|
| `ImmutableItemStack`       | Pass a stack to other code that must not change it                        |
| `LazyItem`, `LazyBlock`    | Refer to another mod's item in a `static final` field, before it is registered |
| `ItemUtil`                 | Compare or copy stacks, find the inventory of a double chest              |
| `InventoryIterator`        | Go through the slots of any inventory                                     |
