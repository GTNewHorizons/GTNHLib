# Events

Put `@EventBusSubscriber` on a class. GTNHLib then registers its event methods for you.

## Listen to events

```java
@EventBusSubscriber(side = Side.CLIENT)
public class MyClientEvents {

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        event.toolTip.add("Hello");
    }
}
```

- Methods must be `public static`.
- You do not choose the event bus. GTNHLib finds the right one from the event type.
- Set `side` if the class uses client-only code. Without it, the class loads on both sides.
- You can listen to events of a mod that may be missing. Mark the method `@Optional.Method(modid = "...")`.

**When it registers.** By default, during `init`. For earlier events, use `phase = Phase.PRE` (`preInit`) or
`phase = Phase.CONSTRUCT` (when Forge creates the mods).

**Turn it on or off.** Add a condition, for example from your config:

```java
@EventBusSubscriber.Condition
public static boolean shouldRegister() {
    return MyConfig.showParticles;
}
```

GTNHLib checks it once, when it registers the class.

## Events you can listen to

| Event                              | Side   | When it fires                                                        |
|------------------------------------|--------|----------------------------------------------------------------------|
| `InventoryChangedEvent.ItemAdded`  | Both   | A player now has more of an item.                                    |
| `InventoryChangedEvent.ItemRemoved`| Both   | A player now has less of an item.                                    |
| `LivingEquipmentChangeEvent`       | Server | A mob or player changes armor or the item in hand.                   |
| `PickBlockEvent`                   | Client | The player middle-clicks. Cancel it to stop the normal action.       |
| `RenderTooltipEvent`               | Client | A tooltip is about to be drawn. Change its colors, position or font, or cancel it. |
| `WorldDeletionEvent`               | Client | The player deletes a single-player world.                            |
| `TeamEvents.…`                     | Server | A [team](teams.md) changes: created, joined, left, renamed…          |

### Items added or removed

```java
@SubscribeEvent
public static void onItemAdded(InventoryChangedEvent.ItemAdded event) {
    if (event.item.getItem() == Items.diamond) {
        // event.getCount(): how many were added
        // event.inventoryCount: how many the player has now
    }
}
```

- Moving items around the inventory fires nothing. Only the total matters.
- NBT is ignored. Two swords with different enchantments count as the same item.
- Changes are checked every 5 ticks by default, so the event can come a little late.
- `event.item` is shared by all listeners. Copy it before you change it.
