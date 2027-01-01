# Getting started

Add one Gradle dependency, then declare GTNHLib in your `@Mod` annotation.

## 1. Add the dependency

This works in any mod made from the GTNH template. In `dependencies.gradle`:

```gradle
dependencies {
    implementation("com.github.GTNewHorizons:GTNHLib:0.12.32:dev")
}
```

Use the latest version from the [releases page](https://github.com/GTNewHorizons/GTNHLib/releases).

If your mod does not use the GTNH template, also add the GTNH Maven repository:

```gradle
repositories {
    maven {
        name = "GTNH Maven"
        url = "https://nexus.gtnewhorizons.com/repository/public/"
    }
}
```

## 2. Declare it in your mod

```java
@Mod(modid = "mymod", dependencies = "required-after:gtnhlib@[0.12.32,)")
public class MyMod {}
```

The number is the oldest version your mod works with. Forge checks it at startup. Without this line, a missing or
outdated GTNHLib can cause a failure later, when your mod uses it.

## 3. Tell your players what to install

Your players need three mods:

- **GTNHLib**
- **GTNHExtLib**, which holds the external libraries GTNHLib uses ([why it is separate](gtnhextlib.md))
- **UniMixins** 0.1.23 or newer

The GTNH modpack already has all three.

## Good to know

- **Client-only classes crash a dedicated server.** Most of them are in a `client` package. Call them only from client
  code.
- **Classes marked `@Deprecated` will be removed one day.** See [what to use instead](deprecated.md).

Next: most mods start with the [config system](config.md).
