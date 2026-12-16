# Configuration

Everything lives in `plugins/Velocyx/config.yml`. The file is created on first start, and every option has a comment
explaining it. When you update Velocyx, new options are added to your file and your settings are kept.

After editing the file, run `/velocyx reload` to apply every change without a restart.

## General

| Option                    | Default | What it does                                                                                                          |
|---------------------------|---------|-----------------------------------------------------------------------------------------------------------------------|
| `threads`                 | `4`     | How many background threads search for spots, shared by every world                                                   |
| `recheck-before-teleport` | `true`  | Checks the spot again right before teleporting, so blocks placed or broken since the world was last saved are noticed |

## Spot queue

The queue keeps a few spots ready per world, so a teleport is handed out instantly. Searches are already fast, so this
mainly helps weak hardware or many players teleporting at once.

| Option                         | Default     | What it does                                                                                |
|--------------------------------|-------------|---------------------------------------------------------------------------------------------|
| `queue.enabled`                | `false`     | Turns the queue on                                                                          |
| `queue.size`                   | `10`        | Spots kept ready per world                                                                  |
| `queue.refill.mode`            | `threshold` | `threshold` refills when the pool runs low, `every` refills after a set number of teleports |
| `queue.refill.at-or-below`     | `4`         | With `threshold`, refill once this many spots or fewer are left                             |
| `queue.refill.after-teleports` | `2`         | With `every`, refill after this many teleports                                              |

## Messages

Each message has a `text`, a `type`, and an optional `sound`.

- `text` uses [MiniMessage](https://docs.papermc.io/adventure/minimessage/format), so colors, gradients, and bold work.
  You can preview it at [webui.advntr.dev](https://webui.advntr.dev).
- `type` is `chat`, `actionbar`, or `both`.
- `sound` takes a Bukkit name like `ENTITY_ENDERMAN_TELEPORT` or a sound key like `minecraft:entity.enderman.teleport`,
  plus a `volume` and `pitch`.

`prefix` is added in front of every message. Set it to `""` to remove it.

`{ms}` in `teleported` is how long the search took, in milliseconds. It is not in the default text; add it to show the
speed, for example `teleported you to <#d95cff>{x} {y} {z}</#d95cff> in <#d95cff>{ms}ms`. Spots handed out by the queue
show `0.00`, since they were found ahead of time.

| Message         | When it is sent                                    | Placeholders                |
|-----------------|----------------------------------------------------|-----------------------------|
| `teleported`    | After a successful teleport                        | `{x}`, `{y}`, `{z}`, `{ms}` |
| `no-spot`       | No safe spot was found                             |                             |
| `cooldown`      | The player is still on cooldown                    | `{seconds}`                 |
| `no-permission` | The player lacks permission for that world         |                             |
| `unknown-world` | The named world does not exist or is not loaded    | `{world}`                   |
| `no-world`      | The world exists but has no random teleport set up | `{world}`                   |
| `reloaded`      | After `/velocyx reload`                            |                             |

## Worlds

Each entry under `worlds:` is a world name with its own rules. Copy a block and rename it to add a world. A world
without a block has no random teleport.

When you add a world, any option you leave out uses the default below, and is written into your file.

| Option                 | Default      | What it does                                                                      |
|------------------------|--------------|-----------------------------------------------------------------------------------|
| `enabled`              | `true`       | Turns random teleport on for this world                                           |
| `aliases`              | none         | Other names players can type, for example `nether` for `world_nether`             |
| `require-permission`   | `false`      | Players need permission to teleport here, see [permissions](commands.md)          |
| `cooldown-seconds`     | `5`          | Seconds a player must wait between teleports in this world                        |
| `center-x`, `center-z` | `0`          | The center the radius is measured from                                            |
| `min-radius`           | `0`          | Players land at least this many blocks from the center                            |
| `max-radius`           | `0`          | Players land at most this many blocks from the center, `0` means no limit         |
| `honor-world-border`   | `true`       | Players always land inside the world border                                       |
| `attempts`             | `4096`       | How many chunks to try before giving up                                           |
| `min-y`, `max-y`       | world limits | The lowest and highest Y a player may land on                                     |
| `headroom`             | `2`          | Empty blocks needed above the landing spot                                        |
| `sample-step`          | `4`          | How many blocks apart the checked spots in each chunk are, `1` checks every block |
| `required-below`       | none         | The player must land on one of these blocks, leave empty to allow any             |
| `banned`               | none         | Blocks to keep away from, each with a distance                                    |
| `open-area.size`       | `0`          | Clear space around the player, `1` is 3x3, `2` is 5x5                             |
| `open-area.height`     | `2`          | How tall that clear space must be                                                 |
| `flat-area.size`       | `0`          | How far around the player the ground must be flat, `0` turns it off               |
| `flat-area.max-drop`   | `0`          | How many blocks the ground may rise or fall in that area                          |

The radius is a square: `max-radius: 1000` means up to 1000 blocks away on each axis.

### Banned blocks

```yaml
banned:
  lava: 3
  water: 2
```

The number is how far away the block must be. `0` only blocks landing directly on it, `1` also checks the blocks
touching the spot, `2` reaches one block further, and so on.

### Nether and other roofed worlds

Set `max-y` below the bedrock ceiling, for example `max-y: 120`, and Velocyx looks for ground under the roof instead of
on top of it.
