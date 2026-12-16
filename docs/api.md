# API

Other plugins can use Velocyx to find safe spots. Compile against the API and install Velocyx on the server. The API only uses Paper types, so it works on every supported version.

## Adding the dependency

```groovy
repositories {
    maven { url 'https://repository.vansencool.net' }
}

dependencies {
    compileOnly 'net.vansencool:VelocyxAPI:1.0.0'
}
```

Use `compileOnly`, since the Velocyx plugin provides the API at runtime. Add `depend: [Velocyx]` to your `plugin.yml` so Velocyx loads first.

## Finding a spot

```java
RTP endpoint = VelocyxAPI.builder()
        .at(world)
        .radius(500, 5000)
        .requireBelow(Material.GRASS_BLOCK, Material.SAND)
        .build();
```

Create an endpoint once and reuse it. It keeps its own threads, so call `endpoint.close()` when your plugin disables.

`search()` can take a moment, so call it off the main thread:

```java
Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
    SearchResult result;
    try {
        result = endpoint.search();
    } catch (IOException failure) {
        return;
    }
    SafeSpot spot = result.spot();
    if (spot == null) {
        return;
    }
    player.teleportAsync(new Location(endpoint.world(), spot.centerX(), spot.y(), spot.centerZ()));
});
```

## Checking a spot again

`search()` reads the world as it was last saved. If players built or broke blocks at the spot since then, it could now be unsafe. `verify(spot)` is an optional extra check for that: it looks at the spot in the live world and returns `false` if it no longer passes your rules. If it returns `false`, search again.

```java
if (endpoint.verify(spot)) {
    player.teleportAsync(new Location(endpoint.world(), spot.centerX(), spot.y(), spot.centerZ()));
}
```

You can skip it. It only matters when the spot's chunk is loaded and changed since the last save, which is rare. When the chunk is not loaded, `verify` returns `true` right away.

It works from any thread. Calling it on the main thread is recommended, since the world cannot change while it runs, but calling it from the same async task as `search()` is fine too. It takes microseconds either way.

## Builder options

| Method                       | What it sets                                                 |
|------------------------------|--------------------------------------------------------------|
| `at(world)`                  | The world to search, required                                |
| `center(x, z)`               | The center the radius is measured from                       |
| `radius(min, max)`           | How far from the center, `0` as max means no limit           |
| `honorBorder(boolean)`       | Whether spots must be inside the world border, on by default |
| `yRange(minY, maxY)`         | The lowest and highest Y to land on                          |
| `headroom(blocks)`           | Empty blocks needed above the spot                           |
| `sampleStep(step)`           | How many blocks apart the checked spots in each chunk are    |
| `requireBelow(materials...)` | Blocks the player must land on                               |
| `ban(materials...)`          | Blocks the player must never land on                         |
| `attempts(count)`            | Chunks to try before giving up                               |
| `threads(count)`             | Background threads for this endpoint                         |
| `advanced(rules)`            | Extra checks, see below                                      |

## Extra checks

```java
AdvancedRules rules = AdvancedRules.create()
        .openArea(1, 2)
        .flatArea(2, 1)
        .bannedNear(Material.LAVA, 3)
        .check(context -> context.relative(0, -1, 0) != null);
```

| Method                           | What it checks                               |
|----------------------------------|----------------------------------------------|
| `openArea(size, height)`         | Clear space around the spot                  |
| `flatArea(size, maxDrop)`        | Flat ground around the spot                  |
| `bannedNear(material, distance)` | A block kept at least this far away          |
| `floorSolidDepth(depth)`         | Solid blocks under the floor, this many deep |
| `neighborSolidDepth(depth)`      | Solid blocks under the 8 neighboring columns |
| `liquidClearance(radius)`        | No liquid around the spot                    |
| `check(context -> ...)`          | Your own check                               |

In your own check, `context.relative(x, y, z)` returns the block at that offset from the floor as Bukkit `BlockData`, or `null` if it is outside the chunk. Return `true` to accept the spot. Your check runs for every candidate, so keep it quick.
