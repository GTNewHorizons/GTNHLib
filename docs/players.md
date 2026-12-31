# Players and server owners

GTNHLib is a library: other mods need it, and it does little on its own. This page lists what you can change.

## Install it

Put these files in the `mods` folder, on the client **and** on the server:

- [GTNHLib](https://github.com/GTNewHorizons/GTNHLib/releases)
- [GTNHExtLib](https://github.com/GTNewHorizons/GTNHExtLib/releases): take the largest `.jar`, without `dev` or `sources`
  in its name
- UniMixins 0.1.23 or newer

The GTNH modpack already has them.

**The game stops with "UniMixins is outdated"?** Update UniMixins to 0.1.23 or newer.

## Change how numbers look

File: `config/gtnhlib-number-formatting.cfg`. You can also change it in the game, in the mods list.

| Option                             | What it does                                                          |
|------------------------------------|-----------------------------------------------------------------------|
| `useForgeFluidMillibuckets`        | `true` shows fluids in `mB`, `false` shows them in `L`                |
| `showFluidUnitInSlots`             | Shows the unit on fluid slots                                         |
| `numberFormatLocale`               | Chooses the separators, such as `1,000` or `1 000`                    |
| `formatPattern`                    | Chooses how very large numbers look: `1.2e13` (`SCIENTIFIC`), `12e12` (`ENGINEERING`) or `1.2*10^13` (`POWER_OF_TEN`) |
| `globalDisableExponentialNotation` | Always shows large numbers in full                                    |

## Other settings

File: `config/gtnhlib.cfg`.

| Option                              | Change it if…                                                                  |
|-------------------------------------|--------------------------------------------------------------------------------|
| `enableConfigSidebar`               | You prefer the old settings screens, without the list of categories on the side |
| `enableTitleOverlay`, `titleScale`, `titleOffsetX`… | You want to hide, resize or move the large titles              |
| `enableResourcePackUpdateCheck`     | You do not want messages about resource pack updates                           |
| `enableTeamCommands`                | Your server uses another team mod                                              |
| `teamCommandRoot`                   | You want another name for `/gtnhteam`                                          |
| `enableLocalizedItemChatComponents` | Players **without** GTNHLib join your server. Set it to `false`, or they cannot read messages that contain item names. |

## Teams

You always have a team, even alone. Mods can share things inside it.

| Command                          | What it does                                  | Who can use it                 |
|----------------------------------|-----------------------------------------------|--------------------------------|
| `/gtnhteam info`                 | Lists the members                             | Everyone                       |
| `/gtnhteam gui`                  | Opens the team screen. Needs the ModularUI2 mod. | Everyone                    |
| `/gtnhteam invite <player>`      | Invites an online player                      | Officers and owners            |
| `/gtnhteam accept [team]`        | Accepts an invitation                         | Everyone                       |
| `/gtnhteam leave`                | Leaves the team. You get a team of your own.  | Everyone                       |
| `/gtnhteam rename <name>`        | Renames the team                              | Owners                         |
| `/gtnhteam promote <player>`     | Raises a player's rank                        | Owners                         |
| `/gtnhteam merge request <team>` | Asks to join your whole team into another one | Owners                         |
| `/gtnhteam disband`              | Ends the team                                 | Owners                         |

If you are the only owner of a team with other members, promote someone to owner before you leave.

`/gtnhteam help` shows all commands. Server operators can manage any team with `/gtnhteam_admin`.

Teams are saved with the world, in the `gtnhteams` folder.

## Commands

| Command                          | What it does                                                | Who can use it |
|----------------------------------|-------------------------------------------------------------|----------------|
| `/title <player> title <text>`   | Shows a large title to a player. Also `subtitle`, `times`, `icon`, `clear` and `reset`. | Operators |
| `/iih`                           | Shows details of the item in your hand, and copies its name for CraftTweaker scripts | Everyone |
| `/resourcepack updateCheck`      | Looks for updates of your resource packs                    | Everyone       |
