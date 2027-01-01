# Text and chat

Send messages, show titles and style tooltips.

## Numbers and names in chat

These chat components are turned into text **on the player's side**, in their language and with their number settings:

| Component                             | Shows                          |
|---------------------------------------|--------------------------------|
| `new ChatComponentNumber(1500)`       | A number                       |
| `new ChatComponentFluid(1000)`        | A fluid amount with its unit   |
| `new ChatComponentEnergy(8192)`       | An energy amount with its unit |
| `new ChatComponentItemName(stack)`    | The name of an item            |
| `new ChatComponentFluidName(fluidStack)` | The name of a fluid         |
| `new ChatComponentBlockName(...)`     | The name of a block            |

```java
player.addChatMessage(
        new ChatComponentText("You found ").appendSibling(new ChatComponentNumber(3))
                .appendText(" ")
                .appendSibling(new ChatComponentItemName(stack)));
```

Players need GTNHLib to read these messages.

To write your own component, extend `AbstractChatComponentCustom` and call
`ChatComponentCustomRegistry.register(MyComponent::new)`.

## Message above the hotbar

Use it for short feedback, such as "Mode: fast". The time is in ticks (20 ticks = 1 second).

```java
// From the server, to one player
GTNHLib.proxy.sendMessageAboveHotbar(player, new ChatComponentText("Mode: fast"), 60, true, true);

// From the client
GTNHLib.proxy.printMessageAboveHotbar("Mode: fast", 60, true, true);
```

The last two values turn on the text shadow and the fade-out.

## Titles

A title is large text in the middle of the screen. The subtitle goes under it.

```java
// From the server, to one player
TitlePacketHandler.sendTimes(player, 10, 70, 20); // fade in, stay, fade out, in ticks
TitlePacketHandler.sendSubtitle(player, new ChatComponentText("Chapter 1"));
TitlePacketHandler.sendTitle(player, new ChatComponentText("The beginning"));
```

Send the title last: it starts the display. From client code, call the same steps on `TitleAPI`: `setTimes`,
`setSubtitle`, `setTitle`.

Operators can do the same with the `/title` command.

## Tooltips

Add lines to any item, even from another mod. Do it on the client, in `postInit` or later, when all items exist.

```java
AnimatedTooltipHandler.addItemTooltip(
        new ItemStack(Items.diamond),
        AnimatedTooltipHandler.translatedText("mymod.tooltip.diamond"));
```

- `addOredictTooltip("ingotIron", ...)` does it for all items of an ore dictionary name.
- `animatedText(...)` makes moving colors.
- `chain(...)` joins several texts.

To change the colors, position or font of the tooltip box, use [`RenderTooltipEvent`](events.md#events-you-can-listen-to).

### A random line that changes

Put `@LoreHolder` on a static `String` field. GTNHLib fills it with one random line from your lang file:

```java
@LoreHolder("mymod.lore.wand.")
public static String wandLore;
```

```properties
mymod.lore.wand.0=It hums quietly.
mymod.lore.wand.1=It smells like toast.
mymod.lore.wand.2=5:This line is picked five times more often.
```

A new line is picked each time the resources load.

## Colors that resource packs can change

Do not write text colors directly in your GUI code. Declare them once:

```java
public class MyColors {

    private static final ColorResource.Factory FACTORY = new ColorResource.Factory("mymod");

    public static final ColorResource TITLE = FACTORY.rgb("title", "0x404040");
    public static final ColorResource OVERLAY = FACTORY.argb("overlay", "0x80FFFFFF");
}
```

Use `MyColors.TITLE.getColor()` when you draw. `rgb` has no transparency, `argb` does.

A resource pack can then change the color. This matters for dark packs, where dark text is unreadable. See
[Change GUI colors](resource-packs.md#change-gui-colors).

## Text width

Use `FontRendering.getStringWidth(text, fontRenderer)`, not the method of `FontRenderer`. The vanilla method is wrong
when the player uses a custom font from Angelica. `trimStringToWidth` and `sizeStringToWidth` also exist.
