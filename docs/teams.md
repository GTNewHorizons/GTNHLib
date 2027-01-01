# Teams

Use teams to share things between players who play together: energy, research, access rights. GTNHLib saves the data for
you.

Every player always has a team. A new player gets a team of their own.

## Find a player's team

```java
Team team = TeamManager.getOrCreateTeam(player.getCommandSenderName(), player.getUniqueID());

if (team.isOfficer(player.getUniqueID())) {
    // ...
}
```

This works on the server only. A player is a `MEMBER`, an `OFFICER` or an `OWNER`.

To do something for each team member who is online, use `TeamManager.forEachOnlineTeamMember(team, member -> ...)`.

## Save your own data in a team

**1. Write a class for the data:**

```java
public class EnergyData implements ITeamData {

    public long energy;

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        tag.setLong("energy", energy);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        energy = tag.getLong("energy");
    }

    @Override
    public void mergeData(Team consumed, Team surviving, ITeamData oldTeamData) {
        energy += ((EnergyData) oldTeamData).energy;
    }
}
```

`mergeData` runs when two teams become one. If you leave it out, the data of the team that disappears is lost.

If data must follow a player who changes team, also override `transferData`.

**2. Register it** in `preInit` or `init`. The name must be unique among all mods:

```java
TeamDataRegistry.register("mymod_energy", EnergyData::new);
```

**3. Use it:**

```java
EnergyData data = (EnergyData) team.getData("mymod_energy");
data.energy += 100;
team.markDirty();
```

**Always call `team.markDirty()` after a change.** Without it, the change is not saved.

## Send team data to the client

Implement `INetworkTeamData` instead of `ITeamData`. After a change on the server, call
`TeamNetwork.syncTeamData(team, "mymod_energy")`.

On the client, read the player's team with `TeamManagerClient.GetTeam()`.

By default, the client gets everything that `writeToNBT` writes. If that is a lot, override `toPacketTag` and
`fromPacketTag` to send less.

## React when a team changes

[Listen to](events.md) the events in `TeamEvents`: `TeamCreateEvent`, `TeamJoinEvent`, `TeamLeaveEvent`,
`TeamKickEvent`, `TeamMergeEvent`, `TeamDisbandEvent`, `TeamRenameEvent`, `TeamPromoteEvent` and `TeamDemoteEvent`.

## Commands

Players manage their team with `/gtnhteam`. See [Players and server owners](players.md#teams).
