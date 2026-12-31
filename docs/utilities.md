# Utilities

Small helpers. Check this list before you write your own.

## Positions

| Class                | Use it to                                                                                    |
|----------------------|----------------------------------------------------------------------------------------------|
| `CoordinatePacker`   | Store x, y, z in one `long`. Good for large sets of positions, with fastutil's `LongOpenHashSet`. |
| `CoordinatePacker2D` | Do the same for x and z, or a chunk                                                          |
| `BlockPos`           | Pass a position as one object, with `up()`, `down()`, `offset(...)`                          |
| `DistanceUtil`       | Compute distances                                                                            |
| `CubeIterator`       | Go through the blocks around a point, from the nearest to the farthest                       |

```java
long key = CoordinatePacker.pack(x, y, z);
int x2 = CoordinatePacker.unpackX(key);
```

> `BlockPos.getAllInBox(...)` gives you **the same object** at each step, with new values. To keep a position, store
> `pos.copy()`.

## Data

| Class                             | Use it to                                                                          |
|-----------------------------------|------------------------------------------------------------------------------------|
| `Lazy<T>`                         | Compute a value the first time you need it, then keep it                           |
| `CasList`, `CasMap`               | Share a list or map between threads, when you read often and write rarely          |
| `NBTJson`                         | Turn NBT into JSON and back                                                        |
| `NbtOps`                          | Use DataFixerUpper codecs with NBT                                                 |
| `Fnv1a32`, `Fnv1a64`              | Compute a fast hash. Not for security.                                             |
| `MemoryUtilities`, `MemoryStack`  | Handle native memory as in LWJGL 3. Free what you allocate.                        |

## Code that runs on the server

| Class                                         | Use it to                                        |
|-----------------------------------------------|--------------------------------------------------|
| `ServerThreadUtil.addScheduledTask(task)`     | Run code on the server's main thread             |
| `ServerPlayerUtils`                           | Find online players                              |

## Numbers typed by the player

`MathExpressionParser.parse("2k*3")` gives 6000. It knows `+ - * / ^`, parentheses and suffixes such as `k` and `M`.
Use it for number fields in a GUI.

## Private fields

`Fields` reads and writes private fields, even `static final` ones, on Java 8 and newer:

```java
Fields.ClassFields<Foo>.Field<Integer> field = Fields.ofClass(Foo.class)
        .getField(Fields.LookupType.DECLARED, "count", int.class);
int count = field.getValue(foo);
```

- `getField` returns `null` if the field does not exist.
- For a Minecraft field, try both names: the readable one (used when you develop) and the `field_…` one (used in the real
  game).

If you can use a mixin or an access transformer, prefer that. Both are easier to maintain.

## Random terrain and shapes

`SimplexSampler` and `PerlinSampler` give smooth random values. Combine them with `OctavesSampler` (more detail),
`ScaledSampler` (larger or smaller shapes) and `NormalizedSampler` (values spread more evenly).

## Bytecode

For coremods: `ClassConstantPoolParser` quickly tells if a class contains some text, so you can skip the others.
`SafeClassWriter` computes stack frames without loading game classes too early. `ASMUtil` has other small helpers.
