# Test mods

Status on a Minecraft 26.4 host, as of 2027-01-01. It comes from logs, test reports and work notes; nothing was re-run
to write it.

- **Untested:** never played in the client. Some of these do start on a server, as the notes say.
- **Doesn't launch:** the last recorded normal start failed.
- **Launches with issues:** runs, with known bugs or with much of the mod still unchecked.
- **Works well:** its main features were tested in scripted play, and its items and placed blocks were looked at in screenshots.

"Nine-mod run" is the run of 2027-01-01 on branch `round50b` (commit `db7d2a3`, not merged or released): Create,
Supplementaries, Quark with Quark Oddities, Furniture and Tinkers' Construct in one client, with Zeta, Moonlight and
Mantle. It passed 369 of 369 scripted steps and 2,644 of 2,644 item model checks, including a save and rejoin. Nobody
has checked all its screenshots or played it by hand.

## 1.21.1 Fabric

| Mod | Status | Notes |
|---|---|---|
| Farmer's Delight (Refabricated 3.3.6) | Untested | |
| Supplementaries 4.1.10 | Untested | |
| Biomes O' Plenty 21.1.0 | Untested | |
| Traveler's Backpack 10.1.41 | Untested | |
| Tech Reborn 5.11.19 | Untested | |
| Waystones 21.1.48 | Untested | |

## 1.21.1 NeoForge

| Mod | Status | Notes |
|---|---|---|
| Create 6.0.10 | Launches with issues | Item icons and most placed blocks look right. Its OBJ models and fluid textures draw (2027-01-01); the display board and lectern controller are not drawn, and the washing recipes it makes up at load time are missing. Glued contraption movement works; fluid from a Tinkers' smeltery into a Create tank is not proven. |
| Supplementaries 3.8.5 | Launches with issues | Item icons and most placed blocks look right; jars draw and hold water, lava, honey and cookies. A cod bucket now goes into a jar (2027-01-01), but only its water shows, not the fish. A faucet moves water from a cauldron into a jar. The globe is not drawn; the tater jar is not checked. |
| Quark 4.1-482 (with Quark Oddities) | Launches with issues | Crate, copper pipe and Trowel checks passed; item icons and the placed blocks viewed look right. The Tiny Potato block draws (2027-01-02); the potato in a Supplementaries jar is not checked. The Matrix Enchanting Table crash is fixed; its look is not checked. |
| CC: Tweaked | Untested | Server only (2026-12-28): starts and runs a startup script, also after a restart. |
| TaCZ 1.2.0 | Launches with issues | 1.2.0-hotfix2, 2027-01-02: guns and ammo draw in the inventory and in first person with arms; the AK-47 fires (a pig died), reloads with R from spare ammo and aims down sights, with muzzle flash and ejected casings. Not checked yet: other fire modes and guns, attachments, the gun smith table, sounds, other players seeing the gun. Scope lenses lose their stencil effect (raw OpenGL), and some hand and player-model mixins are left out. |
| Create Aeronautics | Untested | Planned for later. |

## 1.20.1 Fabric

| Mod | Status | Notes |
|---|---|---|
| Create 6.0.8.1 | Untested | |
| Botania 457 | Untested | |
| Farmer's Delight (Refabricated 2.5.8) | Untested | |
| Supplementaries 3.1.45 | Untested | |
| Modern Industrialization 1.8.6 | Untested | |
| Biomes O' Plenty 19.0.0 | Untested | |

## 1.20.1 Forge

| Mod | Status | Notes |
|---|---|---|
| Tinkers' Construct 3.12.1.231 | Works well | Some overlays are not drawn, such as a banner on a shield. Its placed fluids drew as missing textures until 2027-01-02; they draw now. Also in the nine-mod run. |
| Farmer's Delight 1.3.4 | Works well | The canvas sign editor shows an oak board, but writing works. |
| Quark 4.0-462 (with Quark Oddities) | Doesn't launch | Failed while changing advancements (2026-12-30). A later fix is untested. |
| Supplementaries 3.1.44 | Doesn't launch | Failed on optional data from its library (2026-12-30). A later fix is untested. |
| TaCZ 1.1.8 | Untested | Starts on a server (2026-12-29); never played. |

## 1.19.2 Forge

| Mod | Status | Notes |
|---|---|---|
| Create 0.5.1.i | Untested | |
| Tinkers' Construct 3.8.4 | Untested | |
| Quark 3.4-418 | Untested | |
| Supplementaries 2.4.20 | Untested | |
| MrCrayfish's Gun Mod 1.3.7 | Untested | |
| Immersive Portals 2.3.7 | Untested | |

## 1.18.2 Forge

| Mod | Status | Notes |
|---|---|---|
| Create 0.5.1.i | Untested | |
| Mekanism 10.2.5 | Untested | |
| Botania 435 | Untested | |
| Farmer's Delight 1.2.3 | Untested | |
| Biomes O' Plenty 16.0.0 | Untested | |
| Immersive Engineering 8.4.0 | Untested | |

## 1.16.5 Forge

| Mod | Status | Notes |
|---|---|---|
| Mekanism 10.1.2 | Untested | |
| Botania 420.3 | Untested | |
| Immersive Engineering 5.1.0 | Untested | |
| Quark r2.4-322 | Untested | |
| Tinkers' Construct 3.3.4 | Untested | |
| Biomes O' Plenty 13.1.0 | Untested | |

## 1.12.2 Forge

| Mod | Status | Notes |
|---|---|---|
| MrCrayfish's Furniture Mod 6.3.2 | Launches with issues | Nine-mod run passes. The oven cooks, with its screen and switch (2027-01-02). The mod's client side is not loaded yet (its special block renderers, the mirror entity, some item textures). |
| MalisisDoors 7.3.0 | Untested | |
| ComputerCraft (CC: Tweaked 1.89.2) | Untested | |
| Morph | Untested | |
| Botania r1.10-364.4 | Untested | |
| Ender IO 5.3.72 | Untested | |
| Tinkers' Construct 2.13.0 | Untested | |
| Galacticraft 4.0.7 | Untested | |
| IndustrialCraft 2 2.8.222 | Untested | |

## 1.7.10 Forge

| Mod | Status | Notes |
|---|---|---|
| Fisk's Superheroes 2.4.0 | Untested | |
| IndustrialCraft 2 2.2.827 | Untested | |
| Ender IO 2.3.0 | Untested | |
| Botania r1.8-249 | Untested | Needs Baubles, which the test set lacks. |
| BuildCraft 7.1.26 | Untested | |
| Thaumcraft 4.2.3.5 | Untested | Needs Baubles, which the test set lacks. |
| Tinkers' Construct 1.8.8 | Untested | |
| Applied Energistics 2 rv3-beta-6 | Untested | |
| Biomes O' Plenty 2.1.0 | Untested | |

## 1.6.4 Forge

| Mod | Status | Notes |
|---|---|---|
| Tinkers' Construct 1.5.5.7 | Untested | |
| Biomes O' Plenty 1.2.1 | Untested | |
| Galacticraft 2.0.13 | Untested | |
| Project Red 4.3.7 | Untested | Needs Forge Multipart, which the test set lacks. |
| MrCrayfish's Furniture Mod 3.3.3 | Untested | |
| BetterStorage 0.8.0 | Untested | |
