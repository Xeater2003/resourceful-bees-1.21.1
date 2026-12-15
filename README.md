# Resourceful Bees – Unofficial 1.21.1 Port

An **unofficial** port of [Resourceful Bees](https://github.com/Team-Resourceful/ResourcefulBees)
to **Minecraft 1.21.1 / NeoForge**.

All credit for the mod goes to the original authors, **Team Resourceful**:
Epic_Oreo, ThatGravyBoat, Dawn Felstar, and the texture artists QBert and Joosh.
This fork is based on Epic428's unfinished `1.21.1` branch and is not supported by Team Resourceful,
so please don't report issues with this port to them, or ask for help with it in their Discord.
Report problems here instead: [issues](https://github.com/Xeater2003/resourceful-bees-1.21.1/issues).

If Team Resourceful releases an official 1.21.1 version, use theirs instead; this page will link to it.

This port is modified from the original. The changes are listed under **Status** below, and every
change is in this repository's commit history.

## Licenses

- **Code:** [GNU LGPL v3.0](LICENSE-CODE), same as the original mod.
- **Assets** (textures, models, sounds): [CC BY-NC-SA 4.0](LICENSE-ASSETS), same as the original mod.
  They may not be used commercially.

## Status

Work in progress. The mod compiles and runs on 1.21.1 (NeoForge 21.1.268).

**Working:**

- Bees, nests, honey, honeycombs, the Beepedia and the mod's machines, ported to 1.21.1.
- Silk-touched nests keep their bees, and the item tooltip shows how many are inside.
- **JEI** support: every Beepedia entry (bees, items, spawn eggs) opens its JEI page on click.
- **The One Probe** support.
- New Beepedia **Mutations** tab: what each bee can mutate, and the chance of each mutation.
- **Multiblock centrifuge is back**, as it was in Resourceful Bees 1.16: a solid 3x3 block,
  4 tall, of casings with a controller in the middle of a side, and one screen with the inputs
  on top, the output grid below, an energy bar and tabs for redstone control and the tanks.
  - **Centrifuge**: 3 inputs, 10,000 mB tanks, 50,000 FE buffer.
  - **Elite Centrifuge**: 6 inputs, 50,000 mB tanks, 100,000 FE buffer, and recipes take 30% of the
    time (a 10 second comb takes 3 seconds).
  - It runs the same centrifuge recipes as the small centrifuge, so JEI lists the controllers too.
  - Pipes, cables and buckets work on any block of the structure.
  - Right-clicking any block of a finished centrifuge opens it, whatever is in your hand
    (sneak to place a block against it).
  - New **split** tab (on by default): shift-clicking a stack shares it evenly across the inputs.
  - It is rebuilt on this port's own multiblock core, since the library behind the later
    multi-part centrifuge has no 1.21 version. Changes from 1.16:
    - Right-clicking an unfinished centrifuge says what is wrong and where.
    - Outputs are rolled once when a recipe finishes and wait if the outputs are full.
    - A redstone signal on any block of the structure counts.
    - Recipe progress is kept when the world is saved and reloaded.

- **Walk-in apiary is back**, as it was in Resourceful Bees 1.16: the Tier 1 to 4 Apiary blocks sit
  in a wall of a room you build, and the bees live inside.
  - Walls and roof can be any solid blocks; the floor is not checked. The room is 7 to 16 blocks
    wide and deep and 6 to 10 tall, set from the setup screen (room size is new in this port).
  - The setup screen also moves the room around the apiary, shows an outline of the room
    (with a missing block in red), and has a Validate button and a creative-only Build button.
  - Tiers keep this port's limits: 8, 12, 16 and 20 bees, with shorter hive times per tier.
  - One **Apiary Storage** in the walls gets the combs. It starts with 9 slots; Iron, Gold, Diamond
    and Emerald Storage Upgrades raise it to 27, 54, 81 and 108, and the new **Netherite Storage
    Upgrade** to 216 (two pages).
  - **Apiary Breeders** in the walls are optional: up to 5 breeding lines (parent jar, its food,
    parent jar, its food, empty jar) using this port's breeder recipes, with the baby put in the
    storage. Breeder Upgrades add lines and Breed Time Upgrades make breeding faster.
  - The main screen lists the bees, with locks, and imports and exports bees in jars.
  - Changes from 1.16:
    - The setup screen says why the room is not finished, with the block position.
    - Pipes can take combs from the storage, fill breeders and move jars in and out of the apiary.
    - Bees wait inside while the room is unfinished, so no combs are lost, and they keep the apiary
      as their home while it is repaired. Breaking the apiary lets every bee out alive.
    - Sneak-right-click a storage or breeder with an upgrade to put it in. An upgrade cannot come
      out while items sit in the slots or breeding lines it adds.
    - Bee jars cannot go in the food slots of the Apiary Breeder or the standalone Breeder.
    - The small two-block apiary is gone; the standalone Breeder block stays.

The multiblock centrifuge and the walk-in apiary are new in this port and still need play-testing.
