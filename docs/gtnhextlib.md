# GTNHExtLib

GTNHExtLib is a separate mod that holds external Java libraries. It has no features of its own. GTNHLib needs these
libraries, and your mod can use them too.

## What is inside

| Library                                                       | Use it for                                                    |
|---------------------------------------------------------------|---------------------------------------------------------------|
| [fastutil](https://fastutil.di.unimi.it/)                     | Fast maps, lists and sets, without boxing `int` or `long`     |
| [JOML](https://github.com/JOML-CI/JOML)                       | Vectors and matrices                                          |
| [Brigadier](https://github.com/Mojang/brigadier)              | Commands ([how to use it here](commands.md))                  |
| [DataFixerUpper](https://github.com/Mojang/DataFixerUpper)    | Codecs: turn objects into JSON or NBT and back                |
| [zstd-jni](https://github.com/luben/zstd-jni)                 | Fast compression                                              |
| [jvmdowngrader API](https://github.com/unimined/JvmDowngrader) | Lets mods written with newer Java features run on Java 8     |

## Why it is a separate mod

- **One copy, one version.** If several mods bundled their own fastutil, the game could load the wrong one and crash.
- **Smaller updates.** These libraries are big (about 32 MB) and rarely change. GTNHLib is small (under 2 MB) and changes
  often. Players do not download the big file again at each GTNHLib update.

## Use these libraries in your mod

The GTNHLib dependency already gives you fastutil, JOML, Brigadier, DataFixerUpper and zstd-jni when you compile. You
have nothing to add.

**Do not shade or bundle them in your jar.** That brings back the conflicts GTNHExtLib solves.

## Which file to install

Install **one** of these files, never both:

| File                       | Choose it when                                                                          |
|----------------------------|-----------------------------------------------------------------------------------------|
| `gtnhextlib-<version>.jar` | You are not sure. It contains everything and works offline.                             |
| `…-slim.jar`               | You want a small file. It downloads the libraries the first time the game starts, so that start needs internet. |

Get them from the [GTNHExtLib releases](https://github.com/GTNewHorizons/GTNHExtLib/releases).
