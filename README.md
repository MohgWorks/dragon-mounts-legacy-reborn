# Dragon Mounts: Legacy Reborn

Hatch dragon eggs, raise your own dragons and fly them across the world. For Minecraft 26.4 on **Fabric** and **NeoForge**.

A continuation of [Dragon Mounts: Legacy](https://github.com/MWall541/Dragon-Mounts-Legacy) by Kay9, itself based on the original [Dragon Mounts](https://github.com/ata4/dragon-mounts) by BarracudaATA. Dragon Mounts: Legacy stopped at Minecraft 1.21.1; this port brings it to 26.4. Licensed GPL-3.0, like the original.

![Dragons](docs/screenshots/dragons.png)

## Features

- **8 dragon breeds**: Aether, End, Fire, Forest, Ghost, Ice, Nether and Water, each with its own look, immunities and footstep ability (frost walker, flowers that grow where it steps, snow, scorched ground and more).
- **Hatching**: right-click the vanilla dragon egg to make it hatchable. Eggs take on the breed that fits their surroundings (lava for Fire, snow and ice for Ice, water for Water, high places for Aether, and so on), crack over time and hatch into a baby dragon.
- **Raising**: tame with fish, feed to grow, breed two adults for a new egg (cross-breeding is data-driven).
- **Riding**: saddle an adult dragon and fly. Space to climb, Z to descend, F6 switches camera-driven flight.
- Everything is data-driven: breeds, habitats and abilities live in datapacks, so packs can add new breeds.
- Optional: dragon eggs in dungeon, temple, mansion, igloo, bastion and treasure chests (`use_loot_tables` in `config/dragonmounts-common.json`, off by default like the original).

![Riding](docs/screenshots/flight.png)

## Install

- **Fabric**: needs [Fabric API](https://modrinth.com/mod/fabric-api).
- **NeoForge**: nothing else.

Needed on both the client and the server. Old worlds keep their dragons and eggs (same mod id `dragonmounts`).

## Changes from the 1.21.1 version

- Rewritten for Minecraft 26.4 rendering, saving and registries; runs on Fabric as well as NeoForge.
- Config is a plain JSON file (`config/dragonmounts-common.json` and `-client.json`).
- New spawn egg textures (vanilla no longer has tinted spawn egg templates).
- JEI integration was dropped.

## Credits

- BarracudaATA: original Dragon Mounts.
- Kay9 (MWall541): Dragon Mounts: Legacy, code and art.
- MohgWorks: 26.4 port.

## License

GPL-3.0-only. See [LICENSE](LICENSE).
