# Resource pack authors

With GTNHLib, a resource pack for 1.7.10 can change block models and GUI colors, and tell players about its updates.

## Change a block model

You can use the same files as in modern Minecraft: `blockstates/<block name>.json` and `models/block/…` in the assets
folder of the mod.

It works for most blocks. If a block draws a part with special code (a tile entity renderer), you see both that part and
your model.

See [Models and block states](models-and-block-states.md) for the format.

## Change GUI colors

Some mods let you change their text and background colors. This is useful for dark packs.

Add lines to `assets/<mod>/lang/en_US.lang` in your pack:

```properties
color.resource.mymod.title=E0E0E0
color.resource.mymod.overlay=80202020
```

- 6 characters: red, green, blue.
- 8 characters: transparency first, then red, green, blue.

The mod decides which of the two it needs. The names after `color.resource.` come from the mod's code.

## Tell players about updates

When a player joins a world with your pack on, GTNHLib can check your GitHub releases. If there is a newer version, the
player gets a chat message with a link. Nothing is downloaded on its own.

**1. In your pack**, add this to `pack.mcmeta`, next to `"pack"`:

```json
{
  "pack": {
    "pack_format": 1,
    "description": "My pack"
  },
  "gtnh_resource_pack_updater": {
    "schema": 1,
    "pack_name": "My pack",
    "pack_version": "1.2.0",
    "pack_game_version": "2.8.X",
    "source": {
      "type": "github_releases",
      "owner": "my-github-name",
      "repo": "my-pack"
    }
  }
}
```

**2. In each GitHub release**, add a file named exactly `gtnh-pack-update.json`:

```json
{
  "schema": 1,
  "pack_version": "1.2.0",
  "pack_game_version": "2.8.X"
}
```

- `pack_version` is the version of your pack, with numbers only: `1.2` or `1.2.0`. Raise it at each release, in both
  files.
- `pack_game_version` is the GTNH version the pack is for. Always end it with `.X`: write `2.8.X`, not `2.8` or `2.8.4`.
  For several versions, separate them with `;`, such as `2.7.X;2.8.X`.

A release without this file is ignored. Only the 10 latest releases are checked.

To test, type `/resourcepack updateCheck` in the game.
