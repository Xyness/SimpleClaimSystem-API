package fr.xyness.SimpleClaimSystem.API;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import fr.xyness.SimpleClaimSystem.Enums.WorldMode;
import fr.xyness.SimpleClaimSystem.Types.ChunkKey;
import fr.xyness.SimpleClaimSystem.Types.Claim;
import fr.xyness.SimpleClaimSystem.Types.PlayerData;

/**
 * SimpleClaimSystem public API.
 *
 * <p>Access this API via {@link SCS_API_Provider#get()}.</p>
 */
public interface SCS_API {


    // **********************
    // *  Claim - Queries  *
    // **********************


    /**
     * Gets a claim at the given chunk (synchronous).
     *
     * <p><strong>When to use sync vs async:</strong></p>
     * <ul>
     *   <li>Inside Bukkit event listeners on hot paths (PlayerMoveEvent, BlockPhysicsEvent, etc.)
     *       — the chunk is already loaded and the claim is almost certainly cached, so this call
     *       is effectively O(1) and non-blocking.</li>
     *   <li>Outside listeners (commands, scheduled tasks, GUI handlers, your own helper methods)
     *       — prefer {@link #getClaimAsync(Chunk)}: the first call for a cold chunk may have to
     *       hit the database, which would block the calling thread.</li>
     * </ul>
     *
     * @param chunk The chunk.
     * @return An Optional containing the Claim, or empty if unclaimed.
     * @throws IllegalStateException ({@link ClaimUnavailableException}) when the chunk is claimed
     *         but its claim cannot be read right now; treat it as protected.
     */
    Optional<Claim> getClaim(Chunk chunk);

    /**
     * Gets a claim at the given chunk (asynchronous). Preferred outside hot-path event listeners.
     *
     * @param chunk The chunk.
     * @return A CompletableFuture wrapping an Optional Claim.
     */
    CompletableFuture<Optional<Claim>> getClaimAsync(Chunk chunk);

    /**
     * Gets a claim at the given chunk key (synchronous). See {@link #getClaim(Chunk)} for
     * sync vs async guidance.
     *
     * @param key The chunk key.
     * @return An Optional containing the Claim, or empty if unclaimed.
     * @throws IllegalStateException ({@link ClaimUnavailableException}) when the chunk is claimed
     *         but its claim cannot be read right now; treat it as protected.
     */
    Optional<Claim> getClaim(ChunkKey key);

    /**
     * Gets a claim at the given chunk key (asynchronous). Preferred outside hot-path event listeners.
     *
     * @param key The chunk key.
     * @return A CompletableFuture wrapping an Optional Claim.
     */
    CompletableFuture<Optional<Claim>> getClaimAsync(ChunkKey key);

    /**
     * Gets multiple claims at once (synchronous).
     *
     * @param keys The set of chunk keys to look up.
     * @return A map of chunk key to Optional Claim.
     * @throws IllegalStateException ({@link ClaimUnavailableException}) when the chunk is claimed
     *         but its claim cannot be read right now; treat it as protected.
     */
    Map<ChunkKey, Optional<Claim>> getClaims(Set<ChunkKey> keys);

    /**
     * Gets the claim covering the given location (synchronous). Convenience wrapper around the
     * chunk lookup. See {@link #getClaim(Chunk)} for sync vs async guidance.
     *
     * @param location The location.
     * @return An Optional containing the Claim, or empty if unclaimed.
     * @throws IllegalStateException ({@link ClaimUnavailableException}) when the chunk is claimed
     *         but its claim cannot be read right now; treat it as protected.
     */
    Optional<Claim> getClaim(Location location);

    /**
     * Gets a claim by its owner's UUID and claim name (synchronous).
     *
     * @param ownerUuid The owner's UUID.
     * @param claimName The claim name (case-insensitive).
     * @return An Optional containing the Claim, or empty if not found.
     */
    Optional<Claim> getClaimByOwnerAndName(UUID ownerUuid, String claimName);

    /**
     * Gets all claims owned by a player (synchronous, from cache).
     *
     * @param ownerUuid The owner's UUID.
     * @return A list of claims. May be empty.
     */
    List<Claim> getClaimsByOwner(UUID ownerUuid);

    /**
     * Gets all claims owned by a player from database (asynchronous).
     * Includes full data: members, permissions, flags, banned.
     *
     * @param ownerUuid The owner's UUID.
     * @return A CompletableFuture wrapping a list of claims.
     */
    CompletableFuture<List<Claim>> getClaimsByOwnerAsync(UUID ownerUuid);

    /**
     * Gets all claim names owned by a player (synchronous).
     *
     * @param ownerUuid The owner's UUID.
     * @return A list of claim names. May be empty.
     */
    List<String> getClaimNamesByOwner(UUID ownerUuid);

    /**
     * Gets the members of a claim by owner and claim name (synchronous).
     *
     * @param ownerUuid The owner's UUID.
     * @param claimName The claim name.
     * @return A map of member UUID to role name.
     */
    Map<UUID, String> getClaimMembers(UUID ownerUuid, String claimName);

    /**
     * Gets the banned players of a claim by owner and claim name (synchronous).
     *
     * @param ownerUuid The owner's UUID.
     * @param claimName The claim name.
     * @return A map of banned UUID to unban date.
     */
    Map<UUID, LocalDateTime> getClaimBanned(UUID ownerUuid, String claimName);


    // **************************
    // *  Claim - Modification *
    // **************************


    /**
     * Adds a member to a claim (asynchronous).
     * Persists to database and updates cache. Fires {@code ClaimMemberEvent}; when a listener
     * cancels it the returned future completes without any change.
     *
     * @param claim The claim.
     * @param memberUuid The UUID of the member to add.
     * @param role The role to assign (MEMBER, MODERATOR).
     * @return A CompletableFuture that completes when the operation is done.
     */
    CompletableFuture<Void> addMember(Claim claim, UUID memberUuid, String role);

    /**
     * Adds a member to all claims owned by a player (asynchronous).
     *
     * @param ownerUuid The owner's UUID.
     * @param memberUuid The UUID of the member to add.
     * @param role The role to assign.
     * @return A CompletableFuture that completes when the operation is done.
     */
    CompletableFuture<Void> addMemberToAllClaims(UUID ownerUuid, UUID memberUuid, String role);

    /**
     * Removes a member from a claim (asynchronous).
     * Persists to database and updates cache. Fires {@code ClaimMemberEvent}; when a listener
     * cancels it the returned future completes without any change.
     *
     * @param claim The claim.
     * @param memberUuid The UUID of the member to remove.
     * @return A CompletableFuture that completes when the operation is done.
     */
    CompletableFuture<Void> removeMember(Claim claim, UUID memberUuid);

    /**
     * Removes a member from all claims owned by a player (asynchronous).
     *
     * @param ownerUuid The owner's UUID.
     * @param memberUuid The UUID of the member to remove.
     * @return A CompletableFuture that completes when the operation is done.
     */
    CompletableFuture<Void> removeMemberFromAllClaims(UUID ownerUuid, UUID memberUuid);

    /**
     * Changes the role of a member in a claim (asynchronous). Fires {@code ClaimMemberEvent};
     * when a listener cancels it the returned future completes without any change.
     *
     * @param claim The claim.
     * @param memberUuid The UUID of the member.
     * @param newRole The new role.
     * @return A CompletableFuture that completes when the operation is done.
     */
    CompletableFuture<Void> setMemberRole(Claim claim, UUID memberUuid, String newRole);

    /**
     * Bans a player from a claim (asynchronous). Fires {@code ClaimMemberEvent} with
     * {@code Action.BAN}; when a listener cancels it the returned future completes without any change.
     *
     * @param claim The claim.
     * @param playerUuid The UUID of the player to ban.
     * @param expiration The expiration date of the ban.
     * @return A CompletableFuture that completes when the operation is done.
     */
    CompletableFuture<Void> banPlayer(Claim claim, UUID playerUuid, LocalDateTime expiration);

    /**
     * Unbans a player from a claim (asynchronous). Fires {@code ClaimMemberEvent} with
     * {@code Action.UNBAN}; when a listener cancels it the returned future completes without any change.
     *
     * @param claim The claim.
     * @param playerUuid The UUID of the player to unban.
     * @return A CompletableFuture that completes when the operation is done.
     */
    CompletableFuture<Void> unbanPlayer(Claim claim, UUID playerUuid);

    /**
     * Sets a permission value for a role in a claim (asynchronous).
     *
     * @param claim The claim.
     * @param role The role.
     * @param permission The permission key.
     * @param value The permission value.
     * @return A CompletableFuture that completes when the operation is done.
     */
    CompletableFuture<Void> setPermission(Claim claim, String role, String permission, boolean value);

    /**
     * Sets a flag value for a claim (asynchronous).
     *
     * @param claim The claim.
     * @param flag The flag key.
     * @param value The flag value.
     * @return A CompletableFuture that completes when the operation is done.
     */
    CompletableFuture<Void> setFlag(Claim claim, String flag, boolean value);


    // **************************
    // *  Claim - Lifecycle    *
    // **************************


    /**
     * Creates a claim on a single chunk (asynchronous).
     *
     * <p>Applies the configured default permissions, flags and metadata, fires
     * {@code ClaimCreateEvent} (cancellable) and writes every table in one transaction. Player
     * limits, world rules and economy are <strong>not</strong> checked — this is the integration
     * entry point, the caller decides who may create what.</p>
     *
     * @param ownerUuid The owner's UUID.
     * @param ownerName The owner's name (stored for display).
     * @param claimName The claim name; {@code %n} is resolved to the lowest free number for this owner.
     * @param chunk The chunk to claim.
     * @return A future resolving to the created claim, or empty when the chunk was already claimed
     *         or a listener cancelled the creation.
     */
    CompletableFuture<Optional<Claim>> createClaim(UUID ownerUuid, String ownerName, String claimName, Chunk chunk);

    /**
     * Deletes a claim entirely (asynchronous): every chunk is released, members and bans are
     * dropped, and {@code ClaimDeleteEvent} is fired.
     *
     * @param claim The claim to delete.
     * @return A future resolving to true when the claim was deleted.
     */
    CompletableFuture<Boolean> deleteClaim(Claim claim);

    /**
     * Adds a chunk to an existing claim (asynchronous). Fires {@code ClaimChunkEvent}.
     *
     * @param claim The claim.
     * @param chunk The chunk to add.
     * @return A future resolving to false when the chunk already belongs to a claim or the event
     *         was cancelled.
     */
    CompletableFuture<Boolean> addChunk(Claim claim, Chunk chunk);

    /**
     * Removes a chunk from a claim (asynchronous). Removing the last chunk deletes the claim.
     * Fires {@code ClaimChunkEvent}.
     *
     * @param claim The claim.
     * @param chunk The chunk to remove.
     * @return A future resolving to false when the chunk is not part of the claim or the event
     *         was cancelled.
     */
    CompletableFuture<Boolean> removeChunk(Claim claim, Chunk chunk);

    /**
     * Sets the teleport spawn of a claim (asynchronous). Fires {@code ClaimSpawnChangeEvent}.
     *
     * @param claim The claim.
     * @param location The new spawn location; must be inside the claim.
     * @return A future resolving to false when the location is outside the claim or the event was
     *         cancelled.
     */
    CompletableFuture<Boolean> setSpawnLocation(Claim claim, Location location);

    /**
     * Renames a claim (asynchronous). Fires {@code ClaimRenameEvent}.
     *
     * @param claim The claim.
     * @param name The new name; must be unique for that owner.
     * @return A future resolving to false when the name is already taken or the event was cancelled.
     */
    CompletableFuture<Boolean> setClaimName(Claim claim, String name);

    /**
     * Sets the description of a claim (asynchronous). Fires {@code ClaimDescriptionChangeEvent}.
     *
     * @param claim The claim.
     * @param description The new description.
     * @return A future resolving to false when the event was cancelled.
     */
    CompletableFuture<Boolean> setDescription(Claim claim, String description);

    /**
     * Creates a custom role on a claim (asynchronous), seeded from the claim's own MEMBER
     * permissions — the same behaviour as {@code /claim role create}.
     *
     * @param claim The claim.
     * @param roleName The role name (upper-cased; must not collide with a built-in role).
     * @return A future resolving to false when the role already exists or the name is reserved.
     */
    CompletableFuture<Boolean> createRole(Claim claim, String roleName);

    /**
     * Deletes a custom role from a claim (asynchronous). Members holding it fall back to MEMBER.
     *
     * @param claim The claim.
     * @param roleName The role name.
     * @return A future resolving to false when the role does not exist or is a built-in role.
     */
    CompletableFuture<Boolean> deleteRole(Claim claim, String roleName);


    // *****************************
    // *  Claim - Warps & economy  *
    // *****************************


    /**
     * Tells whether the claim is open as a public warp.
     *
     * @param claim The claim.
     * @return True when anyone can {@code /claim visit} it.
     */
    boolean isWarpOpen(Claim claim);

    /**
     * Opens or closes the public warp of a claim (asynchronous). Fires {@code ClaimWarpToggleEvent}.
     *
     * @param claim The claim.
     * @param open True to open the warp.
     * @return A future resolving to false when the event was cancelled.
     */
    CompletableFuture<Boolean> setWarp(Claim claim, boolean open);

    /**
     * Gets the price a visitor pays the owner on each {@code /claim visit}.
     *
     * @param claim The claim.
     * @return The visit price; 0 when free.
     */
    double getVisitPrice(Claim claim);

    /**
     * Sets the visit price of a claim (asynchronous).
     *
     * @param claim The claim.
     * @param price The new price; negative values are clamped to 0.
     * @return A future that completes when the operation is done.
     */
    CompletableFuture<Void> setVisitPrice(Claim claim, double price);

    /**
     * Gets every owner with at least one open public warp.
     *
     * @return An unmodifiable set of owner UUIDs.
     */
    Set<UUID> getOpenWarpOwners();

    /**
     * Tells whether the claim is currently listed for sale.
     *
     * @param claim The claim.
     * @return True when listed.
     */
    boolean isForSale(Claim claim);

    /**
     * Gets the sale price of a claim.
     *
     * @param claim The claim.
     * @return The price; 0 when not listed.
     */
    double getSalePrice(Claim claim);

    /**
     * Lists or unlists a claim for sale (asynchronous). Fires {@code ClaimSaleEvent}.
     *
     * @param claim The claim.
     * @param forSale True to list it.
     * @param price The asking price; ignored when unlisting.
     * @return A future resolving to false when the event was cancelled.
     */
    CompletableFuture<Boolean> setForSale(Claim claim, boolean forSale, double price);


    // *********************
    // *  Claim - Checks  *
    // *********************


    /**
     * Checks whether a chunk is claimed.
     *
     * @param key The chunk key.
     * @return True if the chunk is part of a claim.
     */
    boolean isClaimed(ChunkKey key);

    /**
     * Checks whether a chunk is claimed.
     *
     * @param chunk The chunk.
     * @return True if the chunk is part of a claim.
     */
    boolean isClaimed(Chunk chunk);

    /**
     * Checks whether a location is inside a claim.
     *
     * @param location The location.
     * @return True if the location is inside a claim.
     */
    boolean isClaimed(Location location);

    /**
     * Checks whether a player has a specific permission in a claim at the given chunk.
     *
     * @param chunk The chunk.
     * @param playerId The player's UUID.
     * @param permission The permission key (e.g. "build", "interact_chest").
     * @return True if permitted, false if denied or chunk is unclaimed.
     */
    boolean hasPermission(Chunk chunk, UUID playerId, String permission);

    /**
     * Checks whether a player is banned from a claim at the given chunk.
     *
     * @param chunk The chunk.
     * @param playerId The player's UUID.
     * @return True if the player is currently banned.
     */
    boolean isBanned(Chunk chunk, UUID playerId);

    /**
     * Checks whether a player is a member of the claim at the given chunk.
     *
     * @param chunk The chunk.
     * @param playerId The player's UUID.
     * @return True if the player is a member (any role except VISITOR).
     */
    boolean isMember(Chunk chunk, UUID playerId);

    /**
     * Gets the role of a player in the claim at the given chunk.
     *
     * @param chunk The chunk.
     * @param playerId The player's UUID.
     * @return The player's role, or VISITOR if not a member or unclaimed.
     */
    String getRole(Chunk chunk, UUID playerId);

    /**
     * Gets a flag value for the claim at the given chunk.
     *
     * @param chunk The chunk.
     * @param flag The flag key (e.g. "creeper_explosions", "pvp").
     * @return The flag value, or null if unclaimed or flag not set.
     */
    Boolean getFlag(Chunk chunk, String flag);


    // **********************
    // *  Player - Queries *
    // **********************


    /**
     * Gets player data (synchronous).
     *
     * @param playerId The player's UUID.
     * @return An Optional containing PlayerData, or empty.
     */
    Optional<PlayerData> getPlayer(UUID playerId);

    /**
     * Gets player data (asynchronous).
     *
     * @param playerId The player's UUID.
     * @return A CompletableFuture wrapping an Optional PlayerData.
     */
    CompletableFuture<Optional<PlayerData>> getPlayerAsync(UUID playerId);

    /**
     * Gets player data by name (asynchronous). Works for offline players.
     *
     * @param playerName The player's name.
     * @return A CompletableFuture wrapping an Optional PlayerData.
     */
    CompletableFuture<Optional<PlayerData>> getPlayerByNameAsync(String playerName);

    /**
     * Gets multiple players' data at once (asynchronous).
     *
     * @param playerIds The list of player UUIDs.
     * @return A CompletableFuture wrapping a map of UUID to Optional PlayerData.
     */
    CompletableFuture<Map<UUID, Optional<PlayerData>>> getPlayersAsync(List<UUID> playerIds);

    /**
     * Gets player names for a list of UUIDs (asynchronous).
     *
     * @param uuids The list of UUIDs.
     * @return A CompletableFuture wrapping a set of player names.
     */
    CompletableFuture<Set<String>> getPlayerNamesAsync(List<UUID> uuids);


    // **********************
    // *  Player - Limits  *
    // **********************


    /**
     * Gets the maximum number of claims a player can create.
     *
     * @param player The player.
     * @return The maximum claims allowed.
     */
    int getMaxClaims(Player player);

    /**
     * Gets the maximum number of chunks a player can claim.
     *
     * @param player The player.
     * @return The maximum chunks allowed.
     */
    int getMaxChunks(Player player);

    /**
     * Gets the maximum claim radius for a player.
     *
     * @param player The player.
     * @return The maximum radius.
     */
    int getMaxRadius(Player player);

    /**
     * Gets the maximum number of members a player can add to a claim.
     *
     * @param player The player.
     * @return The maximum members allowed.
     */
    int getMaxMembers(Player player);

    /**
     * Gets the cost per chunk for a player.
     *
     * @param player The player.
     * @return The cost per chunk.
     */
    double getChunkCost(Player player);

    /**
     * Gets the cost multiplier for a player.
     *
     * @param player The player.
     * @return The cost multiplier.
     */
    double getCostMultiplier(Player player);

    /**
     * Gets the number of chunks currently owned by a player.
     *
     * @param playerId The player's UUID.
     * @return The number of chunks owned.
     */
    int getChunkCount(UUID playerId);

    /**
     * Gets the number of claims currently owned by a player.
     *
     * @param playerId The player's UUID.
     * @return The number of claims owned.
     */
    int getClaimCount(UUID playerId);

    /**
     * Gets how many chunks a single claim of this player may hold. 0 = unlimited.
     *
     * @param player The player.
     * @return The per-claim chunk limit.
     */
    int getMaxChunksPerClaim(Player player);

    /**
     * Gets how many custom roles a claim of this player may hold. 0 = unlimited.
     *
     * @param player The player.
     * @return The custom-role limit.
     */
    int getMaxRoles(Player player);

    /**
     * Gets the teleport delay (in seconds) applied to this player before a claim teleport.
     *
     * @param player The player.
     * @return The delay in seconds; 0 = instant.
     */
    int getTeleportDelay(Player player);

    /**
     * Gets the minimum chunk distance required between this player's claims and other players'.
     *
     * @param player The player.
     * @return The minimum distance in chunks.
     */
    int getMinDistance(Player player);

    /**
     * Gets the remaining claim-fly time of a player, in seconds.
     *
     * @param playerId The player's UUID.
     * @return The remaining seconds; 0 when none.
     */
    long getFlyTime(UUID playerId);


    // ***********************
    // *  World - Settings  *
    // ***********************


    /**
     * Gets the mode of a world.
     *
     * @param world The world.
     * @return The world mode.
     */
    WorldMode getWorldMode(World world);

    /**
     * Gets the permissions applied OUTSIDE any claim in worlds using PROTECTED mode.
     *
     * @return An unmodifiable map of permission key to value.
     */
    Map<String, Boolean> getPermissionsForProtectedMode();

    /**
     * Gets the permissions applied OUTSIDE any claim in worlds using SURVIVAL_REQUIRING_CLAIMS mode.
     *
     * @return An unmodifiable map of permission key to value.
     */
    Map<String, Boolean> getPermissionsForSurvivalRequiringClaimsMode();

    /**
     * Gets the flags applied OUTSIDE any claim in worlds using PROTECTED mode.
     *
     * @return An unmodifiable map of flag key to value.
     */
    Map<String, Boolean> getFlagsForProtectedMode();

    /**
     * Gets the flags applied OUTSIDE any claim in worlds using SURVIVAL_REQUIRING_CLAIMS mode.
     *
     * @return An unmodifiable map of flag key to value.
     */
    Map<String, Boolean> getFlagsForSurvivalRequiringClaimsMode();

    /**
     * Gets a plugin setting value.
     *
     * @param key The setting key (dot-separated path).
     * @return The setting value, or null if not found.
     */
    Object getSetting(String key);

    /**
     * Gets a boolean plugin setting.
     *
     * @param key The setting key.
     * @param defaultValue The default value if not found.
     * @return The boolean value.
     */
    boolean getBooleanSetting(String key, boolean defaultValue);

    /**
     * Gets a string plugin setting.
     *
     * @param key The setting key.
     * @param defaultValue The default value if not found.
     * @return The string value.
     */
    String getStringSetting(String key, String defaultValue);

    /**
     * Gets an integer plugin setting.
     *
     * @param key The setting key.
     * @param defaultValue The default value if not found.
     * @return The integer value.
     */
    int getIntSetting(String key, int defaultValue);

    /**
     * Gets a double plugin setting.
     *
     * @param key The setting key.
     * @param defaultValue The default value if not found.
     * @return The double value.
     */
    double getDoubleSetting(String key, double defaultValue);


    // *****************
    // *  Favourites  *
    // *****************


    /**
     * Tells whether the given player has favourited the given claim.
     *
     * @param playerUuid The player UUID.
     * @param claimId The claim DB id.
     * @return true if the claim is in the player's favourites.
     */
    boolean isFavorite(UUID playerUuid, int claimId);

    /**
     * Adds a claim to the player's favourites and fires a ClaimFavoriteEvent.
     * No-op if the claim is already favourited.
     *
     * @param playerUuid The player UUID.
     * @param claim The claim to favourite.
     * @return true if the claim was newly added, false if already present.
     */
    boolean addFavorite(UUID playerUuid, Claim claim);

    /**
     * Removes a claim from the player's favourites and fires a ClaimFavoriteEvent.
     * No-op if the claim wasn't favourited.
     *
     * @param playerUuid The player UUID.
     * @param claim The claim to unfavourite.
     * @return true if a favourite was removed, false if it wasn't present.
     */
    boolean removeFavorite(UUID playerUuid, Claim claim);

    /**
     * Returns the player's favourited claim ids. Stored ids only — does not check whether each
     * claim still exists. Use {@link #getFavoriteClaims(UUID)} for the resolved-and-cleaned list.
     *
     * @param playerUuid The player UUID.
     * @return A list of claim ids, possibly empty.
     */
    List<Integer> getFavoriteClaimIds(UUID playerUuid);

    /**
     * Returns the player's favourited claims, resolved against the cache. Ids that no longer
     * resolve are dropped from the returned list and lazily cleaned from storage.
     *
     * @param playerUuid The player UUID.
     * @return A list of resolved claims, possibly empty.
     */
    List<Claim> getFavoriteClaims(UUID playerUuid);


    // ******************************
    // *  Custom flags / perms       *
    // ******************************


    /**
     * Registers a custom flag at runtime. Equivalent to
     * {@link SCS_FlagRegistry#registerFlag(FlagDefinition)} but additionally schedules the
     * flag to be back-filled on existing claims (so older claims pick up the default value
     * without waiting for a server restart).
     *
     * <p>Registration in {@code onLoad()} via {@link SCS_FlagRegistry} is preferred — it
     * ensures the default value participates in the startup migration. Use this runtime path
     * when adding flags after enable (e.g. configurable feature toggles).</p>
     *
     * @param definition The flag definition.
     */
    void registerCustomFlag(FlagDefinition definition);

    /**
     * Runtime unregister. Removes the definition and strips the flag's value from every
     * claim (in-memory; DB writes happen asynchronously).
     */
    void unregisterCustomFlag(String key);

    /**
     * Runtime register for a custom role-permission. See
     * {@link #registerCustomFlag(FlagDefinition)} for the registration timing rules — the
     * same caveat applies.
     */
    void registerCustomPermission(PermissionDefinition definition);

    /** Runtime unregister of a custom role-permission. */
    void unregisterCustomPermission(String key);

}
