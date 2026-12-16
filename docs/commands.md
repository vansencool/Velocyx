# Commands and permissions

## Commands

| Command           | What it does                                                                                |
|-------------------|---------------------------------------------------------------------------------------------|
| `/rtp`            | Teleports you to a random safe spot in your current world                                   |
| `/rtp <world>`    | Teleports you to a random safe spot in the named world, by its name or one of its `aliases` |
| `/velocyx reload` | Reloads `config.yml` and applies every change                                               |

## Permissions

| Permission                        | What it allows                                           |
|-----------------------------------|----------------------------------------------------------|
| `velocyx.rtp`                     | Using `/rtp` in worlds that require permission           |
| `velocyx.rtp.<world>`             | Teleporting into that world, when it requires permission |
| `velocyx.rtp.*`                   | Every world                                              |
| `velocyx.bypass.cooldown.<world>` | No cooldown in that world                                |
| `velocyx.bypass.cooldown.*`       | No cooldown in any world                                 |
| `velocyx.reload`                  | Using `/velocyx reload`, given to operators by default   |

A world only checks permissions when its `require-permission` is `true`. Then a player needs both `velocyx.rtp` and
`velocyx.rtp.<world>`. With `require-permission: false`, everyone can use `/rtp` there.

The `.*` permissions work with permission plugins that support wildcards, such as LuckPerms.
