<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="assets/logo/banner_dark.png">
  <img src="assets/logo/banner_light.png" alt="Velocyx" width="420">
</picture>

### *The fastest random teleport plugin for Paper*

A teleport lands in **under a millisecond**.
A typical RTP plugin takes **seconds**.

**Zero lag:** players can spam `/rtp` and MSPT does not move.

</div>

> [!IMPORTANT]
> Velocyx only uses terrain that has already been generated. It never generates new terrain.
>
> Pregenerate your world first (with Chunky or similar). Areas that were never generated simply have no spots.

---

## No lag

Most RTP plugins load chunks on the main server thread to look for a spot, which causes lag spikes. Velocyx never loads
chunks: it reads the saved world files in the background (in a different thread), and the main thread only handles the
teleport.

With a player spamming `/rtp`, MSPT stayed at **2 to 3 ms, the same as an idle server**.

---

## Why it is fast

Most RTP plugins load chunks to look at them, which is slow and happens on the main server thread. Velocyx reads the
saved world files directly and does all of its searching in the background, so it stays fast even when the server is
busy.

Your operating system keeps recently read files in memory. Once Velocyx has read a world's files, they usually stay
there, and every teleport after that runs at full speed:

| World     | Files in memory  | First reads from disk |
|-----------|------------------|-----------------------|
| Overworld | **about 0.7 ms** | about 2.6 ms          |
| Nether    | **about 0.3 ms** | about 1.0 ms          |
| End       | **about 0.4 ms** | about 1.1 ms          |

On a server with free memory where players use `/rtp` regularly, teleports run at the first column. Measured live on a
Ryzen 9 9900X3D on Minecraft 1.21.11, with a player running `/rtp` about once a second. The time is how long finding
and checking a safe spot took. The overworld is slower because its default rules are stricter. The first few teleports
after a restart are slower while the server warms up.

That makes Velocyx the fastest random teleport with full safety checks. It runs on plain Paper, on any existing world,
with nothing extra to set up.

---

## See it

Live teleports, with the time shown in chat each time.

https://github.com/user-attachments/assets/dce0656b-46da-4962-b85f-cfa36e9ce9aa

https://github.com/user-attachments/assets/a285f9bf-ecd2-4c57-ab48-b06b5fb9be91

---

## Features

- **Safe spots:** solid ground, room to stand, no lava or water nearby, open space, flat ground
- **Checked again before teleporting:** if someone built or broke blocks at the spot, it is skipped
- **Radius and world border:** set how close or far from a center players land, and never outside the world border
- **Per world settings:** each world has its own rules, cooldown, and permission
- **Spot queue:** optionally keeps spots ready ahead of time for instant teleports
- **API:** other plugins can use Velocyx for their own teleports

---

## Supported versions

**Paper and its forks, 1.21 through 26.4.** Spigot is not supported. One jar works on every version.

---

## Documentation

- [Configuration](docs/configuration.md): every option in `config.yml`
- [Commands and permissions](docs/permissions.md): `/rtp` and who can use it
- [API](docs/api.md): using Velocyx from your own plugin

---

## License

MIT, see [LICENSE](LICENSE).
