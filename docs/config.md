# Config

Write a class with static fields. GTNHLib turns it into a `.cfg` file and an in-game settings screen.

## Quick start

```java
@Config(modid = "mymod")
public class MyConfig {

    @Config.Comment("How many items the machine makes at once.")
    @Config.DefaultInt(4)
    @Config.RangeInt(min = 1, max = 64)
    public static int itemsPerCycle;

    @Config.Comment("Show particles around the machine.")
    @Config.DefaultBoolean(true)
    public static boolean showParticles;
}
```

Register it at the start of `preInit`:

```java
@Mod.EventHandler
public void preInit(FMLPreInitializationEvent event) {
    ConfigurationManager.registerConfig(MyConfig.class);
}
```

Then read the fields anywhere: `MyConfig.itemsPerCycle`. The file is `config/mymod.cfg`.

If a mixin needs the config, register it earlier: in the constructor of your coremod class.

## Types you can use

`boolean`, `int`, `float`, `double`, `String`, any enum, `int[]`, `double[]` and `String[]`.

Use `int`, not `Integer`. The same goes for the other number types and `boolean`.

Every field of the class is an option, even a private one. If a field is not an option, mark it `@Config.Ignore`.

## Default values and limits

| Annotation                                        | What it does                                      |
|---------------------------------------------------|---------------------------------------------------|
| `@Config.DefaultInt(4)`, `@Config.DefaultString("a")`… | Sets the default. Without it, the default is the value you give the field in the code. |
| `@Config.RangeInt(min = 1, max = 64)`             | Sets the limits. Also `RangeFloat` and `RangeDouble`. |
| `@Config.Pattern("[a-z]+")`                       | Limits a `String` to a regular expression.        |
| `@Config.ModDetectedDefault`                      | Changes the default when another mod is installed. |

> **With GTNHLib 0.12.32 or older, always add `@Config.RangeFloat` to a `float`.** Without it, the lowest value allowed is
> a tiny positive number, so 0 and negative values are changed when the file loads. Add `@Config.RangeDouble` to a
> `double` too: without it, the limits shown to the player are wrong.

## Sort options into categories

Without a category, options go in `general`. You have two ways to change that.

**One class per category.** This is the most common. Give each class its own `category`. They share one file:

```java
@Config(modid = "mymod", category = "machines")
public class MachineConfig { /* options */ }

@Config(modid = "mymod", category = "rendering")
public class RenderConfig { /* options */ }
```

**A category inside another.** Add a static field that holds an object. The options inside it are **not** static:

```java
@Config(modid = "mymod")
public class MyConfig {

    public static final Pipes pipes = new Pipes();

    public static class Pipes {

        @Config.DefaultInt(20)
        public int speed;
    }
}
```

## Change the file name

- `filename = "mymod-client"` gives `config/mymod-client.cfg`.
- `configSubDirectory = "mymod"` puts the file in `config/mymod/`.

## The settings screen

If your mod has no screen of its own, you have nothing to do. A **Config** button appears in the mods list.

To open the screen from your own code, or to choose which classes it shows, write the screen and its factory:

```java
public class MyGuiConfig extends SimpleGuiConfig {

    public MyGuiConfig(GuiScreen parent) throws ConfigException {
        super(parent, "mymod", "My Mod", MyConfig.class);
    }
}

public class MyGuiFactory implements SimpleGuiFactory {

    @Override
    public Class<? extends GuiScreen> mainConfigGuiClass() {
        return MyGuiConfig.class;
    }
}
```

Then point to the factory: `@Mod(guiFactory = "com.example.MyGuiFactory")`.

These annotations change what the screen shows:

| Annotation                    | What it does                                                       |
|-------------------------------|--------------------------------------------------------------------|
| `@Config.RequiresMcRestart`   | Tells the player to restart the game.                              |
| `@Config.RequiresWorldRestart`| Locks the option while a world is open.                            |
| `@Config.Order(1)`            | Sets the position in the list.                                     |
| `@Config.RequiresMod({"NotEnoughItems"})` | Hides the option if the mod is missing. The value still loads. |
| `@Config.ExcludeFromAutoGui`  | Leaves the class out of the automatic screen.                      |

## Translate the options

To get the list of lang keys to translate, start the game with `-Dgtnhlib.dumpkeys=true`. GTNHLib writes them to
`generated-lang-keys/mymod.txt`. Copy them to your lang file.

To choose a key yourself, use `@Config.LangKey("mymod.config.speed")`.

## Use the server's values on the client

Mark a field or a whole class `@Config.Sync`. When a player joins, their game uses the server's values. When they leave,
it goes back to their own.

Values are sent **only when a player joins**. If you change one while the server runs, players must reconnect.

## Save or reload from code

```java
MyConfig.itemsPerCycle = 8;
ConfigurationManager.save(MyConfig.class);
```

To read values from the file again without a restart, mark them `@Config.Reloadable("mymod")`, then call
`ConfigurationManager.reloadConfig(MyConfig.class, "mymod")`.

## Rename or remove an option

When you rename or remove a field, its old line is deleted from the player's file and their value is lost. To rename the
field but keep the player's value, keep the old name in the file: `@Config.Name("oldName")`.
