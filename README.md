<p align="center">
  <img src="https://celestis.dev/banners/simpleclaimsystem2.png" alt="SimpleClaimSystem2">
</p>

# SimpleClaimSystem API

Public API for [SimpleClaimSystem2](https://builtbybit.com/resources/simpleclaimsystem.92437/), a chunk-based land claiming plugin for Spigot, Paper and Folia.

This module allows developers to integrate with SimpleClaimSystem from their own plugins.

## Installation

### Maven

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>com.github.Xyness</groupId>
        <artifactId>SimpleClaimSystem-API</artifactId>
        <version>v2.7.1</version>
        <scope>provided</scope>
    </dependency>
</dependencies>
```

### Gradle (Groovy)

```groovy
repositories {
    maven { url 'https://jitpack.io' }
}

dependencies {
    compileOnly 'com.github.Xyness:SimpleClaimSystem-API:v2.7.1'
}
```

### Gradle (Kotlin DSL)

```kotlin
repositories {
    maven("https://jitpack.io")
}

dependencies {
    compileOnly("com.github.Xyness:SimpleClaimSystem-API:v2.7.1")
}
```

## plugin.yml

Add SimpleClaimSystem as a dependency in your `plugin.yml`:

```yaml
depend: [SimpleClaimSystem]
# or
softdepend: [SimpleClaimSystem]
```

## Usage

### Getting the API instance

```java
import fr.xyness.SimpleClaimSystem.API.SCS_API;
import fr.xyness.SimpleClaimSystem.API.SCS_API_Provider;

// Check if the API is available
if (SCS_API_Provider.isRegistered()) {
    SCS_API api = SCS_API_Provider.get();
}
```

### Get a claim from a chunk

```java
import fr.xyness.SimpleClaimSystem.Types.Claim;

// Synchronous: use this inside Bukkit listeners on hot paths such as PlayerMoveEvent
// because the chunk is already loaded and the claim is almost certainly cached.
Optional<Claim> claim = api.getClaim(player.getLocation().getChunk());
claim.ifPresent(c -> {
    String owner = c.getOwnerName();
    String name = c.getClaimName();
    boolean canBuild = c.getPermission(c.getRole(player.getUniqueId()), "build");
});

// A claimed chunk whose claim cannot be read right now (chunk index still loading, database
// down or slow) is never answered as unclaimed: the synchronous lookups throw an
// IllegalStateException (ClaimUnavailableException). Treat that chunk as protected:
try {
    if (api.getClaim(chunk).isPresent()) {
        // claimed
    }
} catch (IllegalStateException unreadable) {
    // claimed, unreadable for now: refuse what you would refuse in a claim
}

// Asynchronous: use this outside listeners, in commands, scheduled tasks and menus
// the first call for a cold chunk may hit the database, which would block the calling thread.
api.getClaimAsync(chunk).thenAccept(opt -> {
    opt.ifPresent(c -> {
        // Handle claim
    });
});
```

### Get player data

```java
import fr.xyness.SimpleClaimSystem.Types.PlayerData;

Optional<PlayerData> data = api.getPlayer(player.getUniqueId());
data.ifPresent(pd -> {
    String name = pd.getName();
    Map<String, Object> settings = pd.getSettings();
});
```

### Check world mode

```java
import fr.xyness.SimpleClaimSystem.Enums.WorldMode;

WorldMode mode = api.getWorldMode(world);
if (mode == WorldMode.PROTECTED) {
    // World is in protected mode
}
```

### Check claim membership and roles

```java
import fr.xyness.SimpleClaimSystem.Enums.ClaimRole;

Optional<Claim> opt = api.getClaim(chunk);
opt.ifPresent(claim -> {
    UUID playerId = player.getUniqueId();

    // Get role (returns "VISITOR" if not a member)
    String role = claim.getRole(playerId);

    // Check membership
    boolean isMember = claim.isMember(playerId);

    // Check specific permission (works with default and custom roles)
    boolean canInteract = claim.getPermission(role, "interact_chest");

    // Check if banned
    boolean isBanned = claim.isBanned(playerId);

    // Get flags
    boolean explosions = claim.getFlag("creeper_explosions");

    // Get all available roles (defaults + custom)
    List<String> allRoles = claim.getAllRoles();

    // Get custom roles only
    List<String> customRoles = claim.getCustomRoles();

    // Check if a role is a default role
    boolean isDefault = ClaimRole.isDefault(role);
});
```

### Quick checks (no need to get the full Claim object)

```java
// Is this location claimed?
boolean claimed = api.isClaimed(player.getLocation());

// Can this player build here?
boolean canBuild = api.hasPermission(chunk, playerId, "build");

// Is this player banned from this chunk's claim?
boolean banned = api.isBanned(chunk, playerId);

// Get player's role in this chunk (returns String)
String role = api.getRole(chunk, playerId);

// Check a flag
Boolean pvp = api.getFlag(chunk, "pvp");
```

### Manage members (Factions/Kingdoms integration)

```java
// Add a faction member to all claims owned by the leader
api.addMemberToAllClaims(leaderUuid, newMemberUuid, "MEMBER");

// Remove a member who left the faction from all claims
api.removeMemberFromAllClaims(leaderUuid, leavingMemberUuid);

// Add a member to a specific claim
Optional<Claim> opt = api.getClaimByOwnerAndName(ownerUuid, "My Base");
opt.ifPresent(claim -> {
    api.addMember(claim, memberUuid, "MEMBER");
});

// Set a member's role (works with default and custom roles)
api.setMemberRole(claim, memberUuid, "MODERATOR");

// Set a custom role
api.setMemberRole(claim, memberUuid, "BUILDER");
```

### Manage bans

```java
// Ban a player from a claim for 7 days
api.banPlayer(claim, enemyUuid, LocalDateTime.now().plusDays(7));

// Unban a player
api.unbanPlayer(claim, playerUuid);
```

### Modify permissions and flags

```java
// Allow members to build in a claim
api.setPermission(claim, "MEMBER", "build", true);

// Set permission for a custom role
api.setPermission(claim, "BUILDER", "place_block", true);

// Disable PvP in a claim
api.setFlag(claim, "pvp", false);
```

### Player limits and statistics

```java
// Limits
int maxClaims = api.getMaxClaims(player);
int maxChunks = api.getMaxChunks(player);
double cost = api.getChunkCost(player);

// Current counts
int claimCount = api.getClaimCount(player.getUniqueId());
int chunkCount = api.getChunkCount(player.getUniqueId());
```

### Query claims by owner

```java
// Get all claims for a player
List<Claim> claims = api.getClaimsByOwner(ownerUuid);

// Get claim names only
List<String> names = api.getClaimNamesByOwner(ownerUuid);

// Find a specific claim
Optional<Claim> claim = api.getClaimByOwnerAndName(ownerUuid, "My Base");

// Get members/banned of a claim
Map<UUID, String> members = api.getClaimMembers(ownerUuid, "My Base");
Map<UUID, LocalDateTime> banned = api.getClaimBanned(ownerUuid, "My Base");
```

### Plugin settings

```java
boolean economy = api.getBooleanSetting("claims.economy.enabled", false);
String lang = api.getStringSetting("lang", "en_US");
```

### Favorites

```java
// Toggle a favourite
boolean wasNewlyAdded = api.addFavorite(playerUuid, claim);
boolean wasRemoved   = api.removeFavorite(playerUuid, claim);

// Check
boolean fav = api.isFavorite(playerUuid, claim.getId());

// List
List<Integer> ids   = api.getFavoriteClaimIds(playerUuid);
List<Claim>   live  = api.getFavoriteClaims(playerUuid); // ids that no longer resolve are dropped
```

### Listening to favorites

```java
@EventHandler
public void onClaimFavorite(ClaimFavoriteEvent event) {
    Claim claim = event.getClaim();
    UUID playerId = event.getPlayerId();
    if (event.getAction() == ClaimFavoriteEvent.Action.FAVORITE) {
        // player just favourited the claim
    } else {
        // player just unfavourited the claim
    }
}
```

## API reference

### Claim queries

| Method | Sync/Async | Description |
|--------|-----------|-------------|
| `getClaim(Chunk)` | Sync | Get a claim by chunk |
| `getClaim(ChunkKey)` | Sync | Get a claim by chunk key |
| `getClaimAsync(Chunk)` | Async | Get a claim by chunk |
| `getClaimAsync(ChunkKey)` | Async | Get a claim by chunk key |
| `getClaims(Set<ChunkKey>)` | Sync | Bulk get multiple claims |
| `getClaimByOwnerAndName(UUID, String)` | Sync | Find claim by owner + name |
| `getClaimsByOwner(UUID)` | Sync | Get all claims by owner |
| `getClaimsByOwnerAsync(UUID)` | Async | Get all claims by owner (full data from DB) |
| `getClaimNamesByOwner(UUID)` | Sync | Get claim names by owner |
| `getClaimMembers(UUID, String)` | Sync | Get members of a claim |
| `getClaimBanned(UUID, String)` | Sync | Get banned players of a claim |
| `getClaim(Location)` | Sync | Get the claim covering a location *(2.7.1)* |

### Claim modification

| Method | Description |
|--------|-------------|
| `addMember(Claim, UUID, String)` | Add a member to a claim with a role name |
| `addMemberToAllClaims(UUID, UUID, String)` | Add a member to all claims of an owner |
| `removeMember(Claim, UUID)` | Remove a member from a claim |
| `removeMemberFromAllClaims(UUID, UUID)` | Remove a member from all claims of an owner |
| `setMemberRole(Claim, UUID, String)` | Change a member's role |
| `banPlayer(Claim, UUID, LocalDateTime)` | Ban a player from a claim |
| `unbanPlayer(Claim, UUID)` | Unban a player from a claim |
| `setPermission(Claim, String, String, boolean)` | Set a permission for a role |
| `setFlag(Claim, String, boolean)` | Set a flag value |

The member and ban methods fire `ClaimMemberEvent` since 2.7.1. When a listener cancels it, the
returned future completes with nothing changed.

### Claim lifecycle *(2.7.1)*

Applies the configured defaults, fires the matching events and writes every table in one
transaction. Player limits, world rules and the economy are not checked.

| Method | Description |
|--------|-------------|
| `createClaim(UUID, String, String, Chunk)` | Create a claim on one chunk (`%n` in the name = lowest free number). Empty when the chunk is taken or a listener vetoed it |
| `deleteClaim(Claim)` | Delete a claim and release all its chunks |
| `addChunk(Claim, Chunk)` | Add a chunk to a claim |
| `removeChunk(Claim, Chunk)` | Remove a chunk (removing the last one deletes the claim) |
| `setSpawnLocation(Claim, Location)` | Move the claim's teleport point (must be inside the claim) |
| `setClaimName(Claim, String)` | Rename a claim (name must be free for that owner) |
| `setDescription(Claim, String)` | Change the description |
| `createRole(Claim, String)` | Create a custom role, seeded from the claim's MEMBER permissions |
| `deleteRole(Claim, String)` | Delete a custom role; its members fall back to MEMBER |

### Warps & economy *(2.7.1)*

| Method | Description |
|--------|-------------|
| `isWarpOpen(Claim)` | Whether the claim is open as a public warp |
| `setWarp(Claim, boolean)` | Open or close the public warp (fires `ClaimWarpToggleEvent`) |
| `getVisitPrice(Claim)` / `setVisitPrice(Claim, double)` | Price a visitor pays the owner per `/claim visit` |
| `getOpenWarpOwners()` | Every owner with at least one open warp |
| `isForSale(Claim)` / `getSalePrice(Claim)` | Sale state of the claim |
| `setForSale(Claim, boolean, double)` | List or unlist a claim (fires `ClaimSaleEvent`) |

### Claim checks

| Method | Description |
|--------|-------------|
| `isClaimed(ChunkKey)` | Check if chunk is claimed |
| `isClaimed(Chunk)` | Check if chunk is claimed |
| `isClaimed(Location)` | Check if location is in a claim |
| `hasPermission(Chunk, UUID, String)` | Check permission in claim |
| `isBanned(Chunk, UUID)` | Check if player is banned |
| `isMember(Chunk, UUID)` | Check if player is a member |
| `getRole(Chunk, UUID)` | Get player's role name in claim |
| `getFlag(Chunk, String)` | Get flag value in claim |

### Player queries

| Method | Sync/Async | Description |
|--------|-----------|-------------|
| `getPlayer(UUID)` | Sync | Get player data |
| `getPlayerAsync(UUID)` | Async | Get player data |
| `getPlayerByNameAsync(String)` | Async | Get player data by name |
| `getPlayersAsync(List<UUID>)` | Async | Bulk get player data |
| `getPlayerNamesAsync(List<UUID>)` | Async | Get names for UUIDs |

### Player limits & stats

| Method | Description |
|--------|-------------|
| `getMaxClaims(Player)` | Max claims allowed |
| `getMaxChunks(Player)` | Max chunks allowed |
| `getMaxRadius(Player)` | Max claim radius |
| `getMaxMembers(Player)` | Max members per claim |
| `getChunkCost(Player)` | Cost per chunk |
| `getCostMultiplier(Player)` | Cost multiplier |
| `getChunkCount(UUID)` | Current chunk count |
| `getClaimCount(UUID)` | Current claim count |
| `getMaxChunksPerClaim(Player)` | Max chunks in a single claim *(2.7.1)* |
| `getMaxRoles(Player)` | Max custom roles per claim *(2.7.1)* |
| `getTeleportDelay(Player)` | Teleport delay in seconds *(2.7.1)* |
| `getMinDistance(Player)` | Minimum chunk distance between claims *(2.7.1)* |
| `getFlyTime(UUID)` | Remaining claim-fly seconds *(2.7.1)* |

### World & settings

| Method | Description |
|--------|-------------|
| `getWorldMode(World)` | Get world mode |
| `getPermissionsForProtectedMode()` | Permissions applied outside claims in PROTECTED worlds *(renamed in 2.7.1, used to return null)* |
| `getPermissionsForSurvivalRequiringClaimsMode()` | Same for SURVIVAL_REQUIRING_CLAIMS worlds |
| `getFlagsForProtectedMode()` | Flags applied outside claims in PROTECTED worlds *(2.7.1)* |
| `getFlagsForSurvivalRequiringClaimsMode()` | Same for SURVIVAL_REQUIRING_CLAIMS worlds *(2.7.1)* |
| `getSetting(String)` | Get raw setting value |
| `getBooleanSetting(String, boolean)` | Get boolean setting |
| `getStringSetting(String, String)` | Get string setting |
| `getIntSetting(String, int)` | Get integer setting |
| `getDoubleSetting(String, double)` | Get double setting |

### Favorites

| Method | Description |
|--------|-------------|
| `isFavorite(UUID, int)` | Check whether a player has favourited a claim id |
| `addFavorite(UUID, Claim)` | Add a claim to the player's favourites (fires `ClaimFavoriteEvent`) |
| `removeFavorite(UUID, Claim)` | Remove a claim from the player's favourites (fires `ClaimFavoriteEvent`) |
| `getFavoriteClaimIds(UUID)` | Raw list of stored favourite ids |
| `getFavoriteClaims(UUID)` | Resolved live claims (auto-cleans deleted ids) |

## Custom flags & permissions (since v2.5.0)

External plugins can declare their own claim flags and role-permissions. SimpleClaimSystem stores
one value per claim and returns it through `claim.getFlag(key)` and `claim.getPermission(role,
key)`. The `@EventHandler` that reads it and cancels events is yours to write; SCS never calls one
for your definition.

### Registering a custom flag

Register in `onLoad()` so the startup migration seeds the default on existing claims. Registering in
`onEnable` also works, but claims loaded before the registration lack the key until the next
reload.

```java
import fr.xyness.SimpleClaimSystem.API.FlagDefinition;
import fr.xyness.SimpleClaimSystem.API.SCS_FlagRegistry;

public class MyPlugin extends JavaPlugin {

    @Override
    public void onLoad() {
        SCS_FlagRegistry.registerFlag(FlagDefinition.builder("my_flag")
            .defaultValue(true)
            // Optional: separate defaults for PROTECTED / SURVIVAL_REQUIRING_CLAIMS world modes.
            .protectedModeDefault(false)
            .survivalRequiringClaimsModeDefault(true)
            // Optional metadata used by the GUI (titleKey/loreKey resolved against your lang
            // file. SCS ships none for you, the strings are yours to provide.
            .titleKey("my_flag-title")
            .loreKey("my_flag-lore")
            .iconMaterial("DIAMOND")
            // Used in diagnostics + SCS_FlagRegistry.unregisterAllOwnedBy(pluginName).
            .owningPluginName(getName())
            .build());
    }

    @Override
    public void onDisable() {
        // Optional: clean up on reload. SCS will also clean up if your plugin is removed.
        SCS_FlagRegistry.unregisterAllOwnedBy(getName());
    }

    // Your own event listener checks the flag and cancels the event.
    @EventHandler
    public void onSomething(SomeBukkitEvent event) {
        SCS_API api = SCS_API_Provider.get();
        try {
            api.getClaim(event.getLocation().getChunk()).ifPresent(claim -> {
                if (!claim.getFlag("my_flag")) {
                    event.setCancelled(true);
                }
            });
        } catch (IllegalStateException unreadable) {
            event.setCancelled(true); // claimed but unreadable right now: protected
        }
    }
}
```

### Registering a custom role-permission

Same shape, but with per-role defaults. The role names are matched case-insensitively
(uppercase normalized).

```java
import fr.xyness.SimpleClaimSystem.API.PermissionDefinition;
import fr.xyness.SimpleClaimSystem.API.SCS_FlagRegistry;

@Override
public void onLoad() {
    SCS_FlagRegistry.registerPermission(PermissionDefinition.builder("my_perm")
        .defaultPerRole("VISITOR", false)
        .defaultPerRole("MEMBER", true)
        .defaultPerRole("MODERATOR", true)
        // Fallback for any role not explicitly listed (e.g. custom roles created by claim owners).
        .fallbackDefault(false)
        .titleKey("my_perm-title")
        .loreKey("my_perm-lore")
        .iconMaterial("DIAMOND")
        .owningPluginName(getName())
        .build());
}

@EventHandler
public void onSomething(SomeBukkitEvent event) {
    Player player = event.getPlayer();
    SCS_API api = SCS_API_Provider.get();
    api.getClaim(event.getLocation().getChunk()).ifPresent(claim -> {
        String role = claim.getRole(player.getUniqueId());
        if (!claim.getPermission(role, "my_perm")
                && !player.hasPermission("scs.bypass.my_perm")) {
            event.setCancelled(true);
        }
    });
}
```

### Runtime registration via `SCS_API`

If you need to register/unregister at runtime (not at `onLoad`), the same operations are
mirrored on `SCS_API`:

```java
SCS_API api = SCS_API_Provider.get();
api.registerCustomFlag(FlagDefinition.builder("dynamic").build());
api.unregisterCustomFlag("dynamic");
api.registerCustomPermission(PermissionDefinition.builder("dynamic_perm").build());
api.unregisterCustomPermission("dynamic_perm");
```

Runtime registration triggers an immediate backfill on every cached claim (the default
value is written to claims that don't yet have the key, batched into a single DB write).
Runtime unregistration strips the key from cached claims.

### Auto-registered Bukkit permissions

When you register a custom key, SCS automatically declares the matching Bukkit permissions
via `PluginManager.addPermission`:

| Permission node                | Default | Purpose                                                                  |
|--------------------------------|---------|--------------------------------------------------------------------------|
| `scs.bypass.<key>`             | `op`    | Bypass the per-claim check (you read it in your own listener).            |
| `scs.flag.<key>` (flags)       | `op`    | Allow toggling this flag in the GUI.                                      |
| `scs.permission.<key>` (perms) | `op`    | Allow toggling this permission row in the GUI.                            |

You do not need to declare these in your own `plugin.yml`, and they are cleaned up on unregister.

### Caveats

- The `defaultValue` you pass to the builder is only used to
  seed claims that do not have your key yet. After that the stored per-claim value wins,
  changing your builder's default on the next plugin restart will NOT update existing claims.
- Nothing is gated for you. SCS calls no code of yours on any event: the flag is a stored boolean
  and the listener is yours to write.
- The definition itself is never stored, only the per-claim value. If your plugin is uninstalled
  and SCS restarts, the unknown key is stripped by the next startup migration, exactly as a removed
  built-in flag would be.

## Roles

On top of the four default roles, a claim can carry custom ones.

### Default roles

| Role | Description |
|------|-------------|
| `VISITOR` | Non-member, minimal permissions |
| `MEMBER` | Standard member |
| `MODERATOR` | Advanced member with management permissions |
| `OWNER` | Claim owner, full permissions (always returns `true`) |

### Custom roles

Claim owners can create custom roles per claim, each with its own permissions. They sit between
VISITOR and MEMBER in the hierarchy.

```java
// Roles are now String-based (not enum)
String role = claim.getRole(playerId);  // Returns "VISITOR", "MEMBER", "MODERATOR", "BUILDER", etc.

// Check if a role is a default role
boolean isDefault = ClaimRole.isDefault(role);  // true for VISITOR/MEMBER/MODERATOR/OWNER

// Get all roles for a claim (defaults + custom)
List<String> allRoles = claim.getAllRoles();  // ["VISITOR", "BUILDER", "GUARD", "MEMBER", "MODERATOR"]

// Get only custom roles
List<String> custom = claim.getCustomRoles();  // ["BUILDER", "GUARD"]

// Permissions work the same way for default and custom roles
boolean canBuild = claim.getPermission("BUILDER", "place_block");
```

### Migration note

Since v2.1.4 roles are `String` rather than the `ClaimRole` enum. The `Claim` methods taking a
`ClaimRole` are still there: `addMember`, `setPermission`, `getPermission`.

## Mutating a Claim safely

Since v2.3.4, every collection getter on `Claim` (`getMembers()`, `getBanned()`, `getPermissions()`, `getFlags()`, `getOtherThings()`, `getChunks()`, `getCustomRoles()`, `getMemberExpirations()`) returns an unmodifiable view. Calling `put`, `add`, `remove` or `clear` on it throws
`UnsupportedOperationException`.

Mutate through the Claim helpers, or through the `SCS_API` async methods, which also write to the
database and update the caches:

```java
// Throws UnsupportedOperationException: the map you get back is unmodifiable
claim.getMembers().put(memberUuid, "MEMBER");

// The Claim helpers edit memory only, nothing is written
claim.addMember(memberUuid, "MEMBER");
claim.setFlag("pvp", false);
claim.setPermission("MEMBER", "build", true);
claim.banPlayer(uuid, LocalDateTime.now().plusDays(7));

// The SCS_API methods write to the database, update the caches and fire the events
api.addMember(claim, memberUuid, "MEMBER");
api.setFlag(claim, "pvp", false);
api.setPermission(claim, "MEMBER", "build", true);
api.banPlayer(claim, uuid, LocalDateTime.now().plusDays(7));
```

The `Claim` helpers are for in-memory edits when you already know you will persist later, or in a
batch. Most integrations want the `SCS_API` methods instead.

## Events

SimpleClaimSystem fires a Bukkit event for every claim action, so a plugin can react to whatever
happens to a claim.

### Available events

Since v2.3.4 most events fire before the database write and the cache update, so cancelling one
prevents the operation: the DAO write, the cache invalidation, the particles and the Discord webhook
are all skipped, and the player gets the `claim-action-cancelled` message.

| Event | Description | Cancellable |
|-------|-------------|:-----------:|
| `ClaimCreateEvent` | Fired when a claim is created | Yes |
| `ClaimDeleteEvent` | Fired when a claim is deleted | Yes |
| `ClaimExpireEvent` | Fired for each claim the auto-purge is about to delete for owner inactivity. Fired off the main thread. *(fired, and cancellable, since 2.7.1)* | Yes |
| `ClaimEnterEvent` | Fired when a player enters a claim | Yes |
| `ClaimLeaveEvent` | Fired when a player leaves a claim | No |
| `ClaimMemberEvent` | Fired when a member is added, removed, kicked, banned, unbanned, promoted, demoted, or role changed | Yes |
| `ClaimOwnerTransferEvent` | Fired when claim ownership is transferred | Yes |
| `ClaimSaleEvent` | Fired when a claim is listed for sale, sale cancelled, or bought | Yes |
| `ClaimRenameEvent` | Fired when a claim is renamed | Yes |
| `ClaimDescriptionChangeEvent` | Fired when a claim description is changed | Yes |
| `ClaimSpawnChangeEvent` | Fired when a claim spawn location is changed | Yes |
| `ClaimFlagChangeEvent` | Fired when a claim flag is toggled | Yes |
| `ClaimPermissionChangeEvent` | Fired when a claim permission is changed | Yes |
| `ClaimChunkEvent` | Fired when a chunk is added to or removed from a claim | Yes |
| `ClaimMergeEvent` | Fired when multiple claims are merged | Yes |
| `ClaimFavoriteEvent` | Fired when a player favourites or unfavourites a claim | Yes |
| `ClaimWarpToggleEvent` | Fired when a claim's public-warp flag is about to flip | Yes |
| `ClaimVisitEvent` | Fired when a player is about to teleport via `/claim visit` (after ban/warp-closed checks, before payment and TP) | Yes |
| `ClaimTaxEvent` | Fired once per owner and per tax run, before the money moves. `setAmount()` adjusts the bill, cancelling skips the run and leaves the owner's meter untouched. Fired off the main thread, does **not** extend `ClaimEvent`. *(2.7.1)* | Yes |

> Bulk operations, such as kicking or banning somebody from every claim, fire one event per claim
> and only save the claims whose event was not cancelled, so a listener can veto them one at a time.

### Listening to events

```java
import fr.xyness.SimpleClaimSystem.Events.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class MyListener implements Listener {

    @EventHandler
    public void onClaimCreate(ClaimCreateEvent event) {
        Claim claim = event.getClaim();
        UUID creator = event.getPlayerId();
        getLogger().info(claim.getOwnerName() + " created claim " + claim.getClaimName());
    }

    @EventHandler
    public void onClaimEnter(ClaimEnterEvent event) {
        Player player = event.getPlayer();
        Claim claim = event.getClaim();

        // Prevent entering if player is not allowed
        if (someCustomCheck(player, claim)) {
            event.setCancelled(true);
        }
    }

    // Veto destructive operations from your own logic (anti-grief plugin, custom protection, …).
    @EventHandler
    public void onClaimDelete(ClaimDeleteEvent event) {
        Claim claim = event.getClaim();
        if (claim.getOwnerName().equalsIgnoreCase("ProtectedTownHall")) {
            event.setCancelled(true);  // Plugin will skip the DB delete and cache invalidation entirely.
        }
    }

    // Veto chunk additions outside a managed region.
    @EventHandler
    public void onClaimChunk(ClaimChunkEvent event) {
        if (event.getAction() == ClaimChunkEvent.Action.ADD) {
            int x = event.getChunkKey().getX();
            int z = event.getChunkKey().getZ();
            if (isInRestrictedZone(x, z)) {
                event.setCancelled(true);
            }
        }
    }

    // Halve the claim tax during a week-end event, or exempt a rank entirely.
    @EventHandler
    public void onClaimTax(ClaimTaxEvent event) {
        if (isWeekend()) {
            event.setAmount(event.getAmount() / 2);
        }
    }

    // Keep a claim alive even when its owner has been away for months.
    @EventHandler
    public void onClaimExpire(ClaimExpireEvent event) {
        if (isProtectedFromPurge(event.getClaim())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onMemberAction(ClaimMemberEvent event) {
        // Use getRoleName() to get the String role (works for custom roles too)
        String role = event.getRoleName();

        switch (event.getAction()) {
            case ADD -> getLogger().info("Member added as " + role);
            case KICK -> getLogger().info("Member kicked from " + event.getClaim().getClaimName());
            case BAN -> getLogger().info("Player banned from " + event.getClaim().getClaimName());
            case PROMOTE -> getLogger().info("Member promoted to " + role);
            case DEMOTE -> getLogger().info("Member demoted to " + role);
            case ROLE_CHANGE -> getLogger().info("Member role changed to " + role);
        }
    }

    @EventHandler
    public void onPermissionChange(ClaimPermissionChangeEvent event) {
        // getRoleName() returns the String role (can be a custom role)
        String role = event.getRoleName();
        getLogger().info("Permission " + event.getPermission() + " set to " + event.getValue()
            + " for role " + role + " in " + event.getClaim().getClaimName());
    }

    @EventHandler
    public void onClaimSale(ClaimSaleEvent event) {
        switch (event.getAction()) {
            case LISTED -> getLogger().info(event.getClaim().getClaimName() + " listed for $" + event.getPrice());
            case BOUGHT -> getLogger().info(event.getPlayerId() + " bought " + event.getClaim().getClaimName());
            case CANCELLED -> getLogger().info("Sale cancelled for " + event.getClaim().getClaimName());
        }
    }
}
```

### ClaimMemberEvent actions

| Action | Trigger |
|--------|---------|
| `ADD` | Member accepted an invitation |
| `REMOVE` | Member removed via API |
| `KICK` | Member kicked by owner/moderator or dashboard |
| `BAN` | Player banned from claim |
| `UNBAN` | Player unbanned from claim |
| `PROMOTE` | Member promoted |
| `DEMOTE` | Member demoted |
| `ROLE_CHANGE` | Member role changed via `/claim role set` |

### ClaimSaleEvent actions

| Action | Trigger |
|--------|---------|
| `LISTED` | Claim put up for sale |
| `CANCELLED` | Sale cancelled |
| `BOUGHT` | Claim purchased by another player |

### ClaimChunkEvent actions

| Action | Trigger |
|--------|---------|
| `ADD` | Chunk added to a claim |
| `REMOVE` | Chunk removed from a claim |

### Base class

All events extend `ClaimEvent` which provides `getClaim()` to access the claim involved.

## Types

| Class | Description |
|-------|-------------|
| `Claim` | Represents a land claim with chunks, members, permissions, flags, and custom roles |
| `PlayerData` | Player profile with UUID, name, texture, settings |
| `ChunkKey` | Immutable chunk identifier (worldId, x, z) |
| `ClaimRole` | Enum: `VISITOR`, `MEMBER`, `MODERATOR`, `OWNER`, the default roles. `ClaimRole.isDefault(String)` tells them apart |
| `WorldMode` | Enum: `SURVIVAL`, `SURVIVAL_REQUIRING_CLAIMS`, `PROTECTED`, `DISABLED` |

## Requirements

- Java 21+
- Spigot/Paper/Folia 1.21+
- SimpleClaimSystem plugin installed on the server

## Links

- [BuiltByBit](https://builtbybit.com/resources/simpleclaimsystem.92437/)
- [Javadoc](https://javadoc.jitpack.io/com/github/Xyness/SimpleClaimSystem-API/v2.7.1/javadoc/)

## License

This API is provided for integration purposes. SimpleClaimSystem is a premium plugin by Xyness.
