# Number formatting

Use `NumberFormatUtil` for every number a player sees. Numbers then look the same in all mods and follow the player's
own language and settings.

## Pick a method

| You show…                       | Call                             | Result          |
|---------------------------------|----------------------------------|-----------------|
| A number                        | `formatNumber(1234567)`          | `1,234,567`     |
| A number, with little space     | `formatNumberCompact(1234567)`   | `1.23M`         |
| A fluid amount                  | `formatFluid(144000)`            | `144,000 mB`    |
| A fluid amount, on a slot       | `formatFluidSlotAmount(144000)`  | `144K`          |
| Energy                          | `formatEnergy(8192)`             | `8,192 EU`      |

`formatFluidCompact` and `formatEnergyCompact` also exist.

From a trillion up, numbers use the short form `1e12`. The results above are for English. Other languages use their own
separators.

Do not write the unit yourself. Players can choose between `mB` and `L`. If you need the unit alone, call
`NumberFormatUtil.getFluidUnit()`.

## Change the format

```java
String text = NumberFormatUtil.formatNumber(efficiency, new FormatOptions().setDecimalPlaces(1));
```

The default is 2 decimal places. You can also call `disableExponentialFormatting()` or `setRoundingMode(...)`.

## Format on the client, not on the server

The server does not know the player's language or settings. If the text comes from the server, send a chat component. The
player's game then does the formatting:

```java
player.addChatMessage(new ChatComponentText("Stored: ").appendSibling(new ChatComponentEnergy(8192)));
```

See [chat components](text-and-chat.md#numbers-and-names-in-chat).

## Roman numerals

`RomanNumerals.toRoman(4)` gives `IV`. It works up to 3999.
