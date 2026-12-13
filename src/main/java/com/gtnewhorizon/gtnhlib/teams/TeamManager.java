package com.gtnewhorizon.gtnhlib.teams;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import javax.annotation.Nonnull;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import com.gtnewhorizon.gtnhlib.GTNHLib;
import com.gtnewhorizon.gtnhlib.teams.TeamEvents.TeamCreateEvent;
import com.gtnewhorizon.gtnhlib.teams.TeamEvents.TeamMergeEvent;
import com.gtnewhorizon.gtnhlib.util.ServerPlayerUtils;

import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;

public class TeamManager {

    protected static final List<Team> TEAMS = new ArrayList<>();
    protected static final Map<UUID, Team> TEAM_MAP = new HashMap<>();
    protected static final Map<UUID, Team> PLAYER_TEAM_CACHE = new HashMap<>();
    protected static final Map<UUID, Set<Team>> PENDING_INVITES = new HashMap<>();
    // keyed by target team, value is the set of source teams requesting to merge into it
    protected static final Map<Team, Set<Team>> PENDING_MERGE_REQUESTS = new HashMap<>();

    protected static final Set<UUID> REMOVED_TEAMS = new ObjectOpenHashSet<>();

    public static boolean isTeamNameValid(String name) {
        if (name == null || name.isEmpty()) return false;
        for (Team team : TEAMS) {
            if (team.getTeamName().equals(name)) {
                return false;
            }
        }
        return true;
    }

    public static Map<UUID, Team> getTeamMap() {
        return Collections.unmodifiableMap(TEAM_MAP);
    }

    /**
     * Get a team by player's UUID. It is generally recommended to use {@link #getOrCreateTeam(String, UUID)}, as this
     * guarantees a non-null team!
     */
    @Nullable
    public static Team getTeamByPlayer(@Nonnull UUID playerUuid) {
        Team foundTeam = PLAYER_TEAM_CACHE.get(playerUuid);
        if (foundTeam != null && foundTeam.isMember(playerUuid) && TEAM_MAP.containsKey(foundTeam.getTeamId())) {
            return foundTeam;
        }
        // Cache miss
        for (Team team : TEAMS) {
            if (team.isMember(playerUuid)) {
                PLAYER_TEAM_CACHE.put(playerUuid, team);
                return team;
            }
        }
        PLAYER_TEAM_CACHE.remove(playerUuid);
        GTNHLib.LOG.error(
                "Unable to find team for player {} ({})",
                playerUuid,
                ServerPlayerUtils.getPlayerName(playerUuid));
        return null;
    }

    public static Team getTeamByName(String teamName) {
        for (Team team : TEAMS) {
            if (team.getTeamName().equals(teamName)) {
                return team;
            }
        }
        return null;
    }

    public static Team getTeamById(UUID id) {
        return TEAM_MAP.get(id);
    }

    /**
     * Returns the player's current team, creating a solo team for them if they are not in one.
     */
    @NotNull
    public static Team getOrCreateTeam(String playerName, UUID playerUuid) {
        Team existing = getTeamByPlayer(playerUuid);
        if (existing != null) return existing;

        return createTeam(playerName, playerUuid);
    }

    public static Team createTeam(String playerName, UUID playerUuid) {
        Team team = new Team(playerName + "'s Team", UUID.randomUUID());
        team.initializeData(TeamDataRegistry.getRegisteredKeys().toArray(new String[0]));
        team.addOwner(playerUuid);
        PLAYER_TEAM_CACHE.put(playerUuid, team);
        MinecraftForge.EVENT_BUS.post(new TeamCreateEvent(team, playerUuid));
        TEAMS.add(team);
        TEAM_MAP.put(team.getTeamId(), team);
        team.markDirty();
        return team;
    }

    /**
     * Merges the consumed team into the surviving team. All members of the consumed team become members of the
     * surviving team. {@link ITeamData#mergeData} is called on all registered data types. The consumed team is
     * disbanded afterward.
     */
    public static void mergeTeams(Team surviving, Team consumed) {
        if (surviving.getTeamId().equals(consumed.getTeamId())) {
            GTNHLib.LOG.error("Cannot merge team into itself.");
            return;
        }
        for (UUID uuid : consumed.getMembers()) {
            PLAYER_TEAM_CACHE.put(uuid, surviving);
            surviving.addMember(uuid);
        }

        for (String dataKey : TeamDataRegistry.getRegisteredKeys()) {
            ITeamData survivingData = surviving.getData(dataKey);
            ITeamData consumedData = consumed.getData(dataKey);
            if (survivingData != null && consumedData != null) {
                survivingData.mergeData(consumed, surviving, consumedData);
            }
        }

        MinecraftForge.EVENT_BUS.post(new TeamMergeEvent(consumed, surviving));
        TEAMS.remove(consumed);
        TEAM_MAP.remove(consumed.getTeamId());
        PENDING_MERGE_REQUESTS.remove(consumed);
        PENDING_MERGE_REQUESTS.forEach((target, sourceSet) -> sourceSet.remove(consumed));
        surviving.markDirty();
        consumed.markRemoved();

        PENDING_INVITES.forEach((player, teamSet) -> teamSet.remove(consumed));
    }

    public static void transferTeamData(Team prevTeam, Team newTeam, UUID playerId, TeamDataTransferReason reason) {
        for (Entry<String, ITeamData> entry : newTeam.getAllDataEntries()) {
            entry.getValue().transferData(prevTeam, newTeam, playerId, prevTeam.getData(entry.getKey()), reason);
        }
    }

    public static void forEachOnlineTeamMember(Team team, Consumer<EntityPlayerMP> consumer) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) return;
        Set<UUID> members = team.getMembers();
        for (EntityPlayerMP playerEntity : server.getConfigurationManager().playerEntityList) {
            if (members.contains(playerEntity.getUniqueID())) {
                consumer.accept(playerEntity);
            }
        }
    }

    public static void addPendingInvite(UUID uuid, Team team) {
        PENDING_INVITES.computeIfAbsent(uuid, k -> new HashSet<>()).add(team);
    }

    public static Set<Team> getPendingInvites(UUID uuid) {
        return PENDING_INVITES.getOrDefault(uuid, Collections.emptySet());
    }

    public static void removePendingInvite(UUID uuid, Team team) {
        Set<Team> invites = PENDING_INVITES.get(uuid);
        if (invites == null) return;
        invites.remove(team);
        if (invites.isEmpty()) PENDING_INVITES.remove(uuid);
    }

    public static void removeAllPendingInvites(UUID uuid) {
        PENDING_INVITES.remove(uuid);
    }

    public static void addPendingMergeRequest(Team source, Team target) {
        PENDING_MERGE_REQUESTS.computeIfAbsent(target, k -> new HashSet<>()).add(source);
    }

    public static Set<Team> getPendingMergeRequests(Team target) {
        return PENDING_MERGE_REQUESTS.getOrDefault(target, Collections.emptySet());
    }

    public static void removePendingMergeRequest(Team source, Team target) {
        Set<Team> mergeRequests = PENDING_MERGE_REQUESTS.get(target);
        if (mergeRequests == null) return;
        mergeRequests.remove(source);
        if (mergeRequests.isEmpty()) PENDING_MERGE_REQUESTS.remove(target);
    }

    public static boolean hasPendingMergeRequest(Team source, Team target) {
        Set<Team> mergeRequests = PENDING_MERGE_REQUESTS.get(target);
        return mergeRequests != null && mergeRequests.contains(source);
    }

    /**
     * Adds a team, but only if the same team (same name, same owners and same members) does not already exist.
     *
     * @param team Team to be added.
     * @return True if a new team was added, false if this is a duplication of an existing team.
     *
     *         This fixes an issue where the same team would be saved twice to the NBT data after world reload in
     *         singleplayer.
     */
    public static boolean addTeamDeduplicated(Team team) {
        for (Team otherTeam : TEAMS) {
            if (team.getTeamName().equals(otherTeam.getTeamName()) && team.getOwners().equals(otherTeam.getOwners())
                    && team.getMembers().equals(otherTeam.getMembers())) {
                return false;
            }
        }
        TEAMS.add(team);
        TEAM_MAP.put(team.getTeamId(), team);
        return true;
    }

    public static void clear() {
        TEAMS.clear();
        TEAM_MAP.clear();
        REMOVED_TEAMS.clear();
        PLAYER_TEAM_CACHE.clear();
        PENDING_INVITES.clear();
        PENDING_MERGE_REQUESTS.clear();
    }
}
