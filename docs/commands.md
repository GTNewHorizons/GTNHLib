# Commands and game rules

## Add a command

Use Brigadier, the command library of modern Minecraft. It reads the arguments, completes them with Tab and shows the
errors. You only write the action.

Register your commands in `FMLServerAboutToStartEvent`. **Do it at each server start**: the list is emptied each time.

```java
import static com.gtnewhorizon.gtnhlib.util.CommandUtils.argument;
import static com.gtnewhorizon.gtnhlib.util.CommandUtils.literal;

@Mod.EventHandler
public void serverAboutToStart(FMLServerAboutToStartEvent event) {
    BrigadierApi.getCommandDispatcher().register(
            literal("charge").requires(sender -> sender.canCommandSenderUseCommand(2, "charge"))
                    .then(argument("amount", IntegerArgumentType.integer(1, 100)).executes(ctx -> {
                        int amount = IntegerArgumentType.getInteger(ctx, "amount");
                        return CommandUtils.success(ctx.getSource(), "mymod.command.charge.done", amount);
                    })));
}
```

This adds `/charge <1 to 100>`, for operators only (level 2).

- `literal("...")` is a fixed word. `argument("...", type)` is a value the player types.
- `CommandUtils.success` and `CommandUtils.error` send a translated message and return the right result.
- Your mod must load after GTNHLib. `required-after:gtnhlib` in `@Mod` does that.

The [Brigadier page](https://github.com/Mojang/brigadier#usage) explains more, such as nested commands.

## Add a game rule

Register it in `preInit` or `init`. Players can then change it with `/gamerule`.

```java
public class RuleFastMachines implements IGameRule {

    public static final RuleFastMachines INSTANCE = new RuleFastMachines();

    @Override
    public String getName() {
        return "fastMachines";
    }

    @Override
    public String defaultValue() {
        return "false";
    }
}
```

```java
GameRuleRegistry.registerGameRule(RuleFastMachines.INSTANCE);

boolean fast = RuleFastMachines.INSTANCE.queryBooleanValue(world);
```

If you read the value very often, override `onValueUpdated` and keep the value in a field. GTNHLib calls it when the rule
changes.

The name must be unique. If another mod uses the same one, the game crashes at startup. Names that contain your mod's
name are safer.

## Commands that come with GTNHLib

See [Players and server owners](players.md#commands).
