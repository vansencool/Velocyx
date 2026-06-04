<div align="center">

# **Velocyx**
### *The fastest random teleport engine ever built for Paper*

**It reads raw `.mca` region files. No chunk loading. No generation. No main thread.**

A teleport lands in **0.592 ms**. The scanner sustains **401,432 chunks per second**.
A typical RTP plugin does **30**.

</div>

> [!IMPORTANT]
> Velocyx reads terrain that already exists on disk. It does not generate world.
>
> Pair it with a pregenerated world (Chunky or similar) and it scans the generated area at full speed. Search over ungenerated territory and it simply finds nothing there.
>
> Documentation is in progress.

---

## Why it is fast, and why that matters

Velocyx never asks the server for anything. It reads the raw `.mca` region file off disk itself, decodes only the bytes a safety check touches, and scans across a worker pool. No entities. No block entities. No ticking. Scan a chunk, move to the next, never block the main thread.

The result is roughly **three orders of magnitude**:

| | Velocyx | A typical RTP plugin |
| --- | --- | --- |
| Throughput | **~65,000 chunks/s** | ~35 chunks/s |
| One teleport | **~0.59 ms** | seconds |

Measured on a Ryzen 9 9900X3D with 32 GB of memory, over a pregenerated world. The typical figure is measured against the exact load and check code BetterRTP uses, not a guess.

The ~65,000 figure is the full pipeline: read, decompress, decode, and run every safety check. With the region data already decoded in memory, so no decompression or decoding is left to do, the raw scanner sustains **over 400,000 chunks per second**.

A plugin that loads a chunk to look at it does not just pay what Velocyx pays. It pays all of that and far more. To read one surface column, the server rebuilds the entire live chunk:

- reads and decompresses the region data, the same as Velocyx
- decodes every section through the Mojang codec, the slow path, and decodes all of the chunk data, not only the blocks a check needs
- builds the block entities, the entities, the heightmaps, and the lighting
- runs thousands of checks and allocations along the way
- and it is scheduled to load later, not handed back at once, and the read happens back on the main thread

That is the ~30 milliseconds per chunk. Velocyx reads the raw bytes for the columns it checks and nothing else, off the main thread, so the same answer costs microseconds.

A live `/rtp` finds and validates a landing spot in **about 0.2 to 0.6 ms** on the machine above once the server has run for a moment, scanning a handful of chunks before one passes every rule. Slower hardware lands around two to four times that, which is still instant to a player, and the exact time shifts with how much terrain a world packs in. The very first teleport after a fresh boot is slower while the code compiles, then settles into that range and stays there for the life of the process.

And faster is never just a nicer number. A slower approach is slower on every machine, and it gets worse exactly when the server is busy, because it is competing for the same main thread everything else needs. Velocyx stays off that thread entirely, so it holds up under load instead of falling apart under it. Whatever your hardware, faster here means faster there too.

---

## See it

Live teleports, with the time shown in chat each time.

https://github.com/user-attachments/assets/dce0656b-46da-4962-b85f-cfa36e9ce9aa

https://github.com/user-attachments/assets/a285f9bf-ecd2-4c57-ab48-b06b5fb9be91

---

## Features

- **Raw region reading** - reads `.mca` files directly, never touches the server chunk system, never generates, never holds chunk tickets
- **Massively multithreaded** - searches fan out across a persistent worker pool with zero per request setup
- **Real spot validation** - solid floor, headroom, no liquid, open area, flat ground. Players never land in walls, water, trees, or on a cliff edge
- **Fluent builder API** - configure an endpoint in a few lines, with opt in advanced checks and custom predicates
- **True block fidelity** - resolves real Minecraft block states, so solidity, fluids, and identity match the game exactly

---

## Supported versions

**1.21 through 26.1.** Future versions will be added when possible. Versions below 1.21 will not be supported.

---

## How it works

1. Read the chunk straight out of the region file off the main thread
2. Decode only the block data a safety check needs
3. Scan columns from the surface down, validating the floor and surroundings against the configured rules
4. Teleport the player on the main thread once a spot is validated

Everything except the final teleport runs off the main thread.
