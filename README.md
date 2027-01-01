# UniversalCraft

UniversalCraft is a Minecraft mod loader that runs mods made for **other loaders and other Minecraft versions**. You put the
original mod files in your `mods` folder; UniversalCraft translates them when the game starts.

It runs on **Minecraft Java Edition 26.4**. Most of the work so far has gone into Forge mods made for 1.20.1.

> **This is experimental.** Some mods work, many don't yet, and a mod can load and still behave wrongly.
> Make a new world or back up yours before you use it.

## What works

These mods, made for Forge 1.20.1, are tested on 26.4 with scripted play in the real game and on a test server:

| Mod | State on 26.4 |
|---|---|
| Tinkers' Construct and Mantle | Playable: smeltery, melting and alloys, casting, tool building, repairs, part swaps, modifiers, bows and armour |
| Farmer's Delight | Playable: cooking pot, cutting board, crops, rich soil, meals and signs |
| 17 small Forge mods | All convert and load on the test server without errors |

On **1.21.10**, Farmer's Delight and the small mods run on the test server. The real game there is tested much less.

Known problems:

- The recipe book of mod machines has no search and no tabs. On 1.21.10 it does not open.
- With Farmer's Delight, the canvas sign editor shows an oak board, but writing works.
- Some armour and overlays are not drawn, for example a banner on a Tinkers' shield.

What to expect from other mods:

- **Small Forge mods** have the best chance. NeoForge mods are translated too, but are tested much less.
- **Large mods** usually need work of their own first. UniversalCraft tells you about the problems it found before the game starts.
- **Fabric mods made for 26.4** are loaded as they are. Fabric API is included.
- **Fabric mods made for other versions** are not translated from the `mods` folder yet. See
  [Use it as a Fabric mod](#use-it-as-a-fabric-mod).
- **Not supported:** Quilt-only mods, LiteLoader mods, Forge mods for 1.16 and older, and Bukkit or Paper plugins.

## Install the loader

You need Minecraft Java Edition and about 4 GB of memory for the game. You don't need to install Fabric or Forge.

All downloads are on the [Releases page](https://github.com/crazychicken0/universalcraft/releases). The installer and the Prism file are new. So
far they were only tested with scripts on Windows, so please [report](https://github.com/crazychicken0/universalcraft/issues) what goes wrong.

### Prism Launcher

1. Download `UniversalCraft-26.4-prism.zip`. Don't unzip it.
2. In Prism, click **Add Instance**, then **Import**. Choose the file and click **OK**.
3. Select the new instance, click **Edit**, open **Settings**, then **Java**, and set the maximum memory to 4096 MiB.
4. Put your mods in the instance's `mods` folder and start it.

### Minecraft Launcher (the vanilla launcher)

1. Close the Minecraft Launcher.
2. Download `UniversalCraft-installer.jar` and double-click it. It needs Java 17 or newer. If nothing opens, install
   [Java](https://adoptium.net/) or run `java -jar UniversalCraft-installer.jar` in a terminal.
3. Click **Install**.
4. Put your mods in the folder that the installer shows. Normally that is `universalcraft-game/mods` inside your Minecraft folder.
5. Open the launcher, choose **UniversalCraft 26.4** next to the Play button, and start it.

UniversalCraft gets its own game folder, so your other worlds, mods and settings stay as they are. The installer makes a backup of the
launcher's profile file before it adds the new profile.

The launcher may warn that this version is modified and not made by Mojang. That is true of every mod loader.

### Install by hand

**Prism Launcher**

1. Download `UniversalCraft-26.4-prism-manual.zip` and unzip it.
2. In Prism, click **Add Instance** and make a normal instance for Minecraft **26.4**, without a mod loader.
3. Select the instance, click **Edit** and open **Version**.
4. Click **Import Components** and choose `dev.universalcraft.loader.json` from the zip. "UniversalCraft" appears in the list.
5. Click **Open libraries** and copy the jar from the zip's `libraries` folder into the folder that opens.
6. Set the memory and add your mods as described above.

**Minecraft Launcher**

1. Start Minecraft **26.4** once without mods. Then close the game and the launcher.
2. Download `UniversalCraft-26.4-vanilla-manual.zip` and unzip it.
3. Open your Minecraft folder. On Windows, press Win+R and enter `%APPDATA%\.minecraft`. On macOS it is
   `~/Library/Application Support/minecraft`, on Linux `~/.minecraft`.
4. Copy the folders `versions` and `libraries` from the zip into it. Let your system merge them with the folders that are already there.
5. Open the launcher, go to **Installations** and click **New installation**.
6. Choose the version **universalcraft-0.5.6-26.4**. It is near the end of the list, with the other installed versions.
7. Under **Game directory**, choose a new, empty folder, so your other worlds and mods stay apart. Click **Create**.
8. Make a folder `mods` in that game directory, put your mods in it and start the installation.
## The first start

- Put the **original mod files** in `mods`, exactly as you downloaded them, with the other mods they need.
- The first start with new mods takes longer. UniversalCraft downloads Minecraft's files for the versions your mods were made for,
  and translates the mods. A small loading window lets you play Snake while it works. Later starts use the stored result.
- If a mod has known problems, a window lists them and asks what to do: load it anyway, start without it, or quit.
  Tinkers' Construct and Farmer's Delight show this window too; choose to load them anyway.
- Your mod files are never changed. Translated copies and reports are in `.universalcraft` in the game folder.

## If something goes wrong

- **The launcher can't find `universalcraft-loader`:** install again. If you did it by hand, the jar from the zip's `libraries` folder is missing or in the
  wrong place.
- **"missing jar" in the log:** delete `.universalcraft/loader` in the game folder and start again.
- **The game stops at the start:** remove the mods you added last, then add them back a few at a time.
- **On Windows, the game sometimes closes while it loads, with no crash report:** this is a fault in Java that plain Minecraft 26.4 has too.
  Start the game again. Version 0.5.4 and later set the Java option `-XX:StackShadowPages=38`, which should make it rarer; you can also add it
  yourself in the launcher's Java settings.
- **To translate everything again:** delete `.universalcraft/cache` in the game folder.

To report a problem, open an [issue](https://github.com/crazychicken0/universalcraft/issues) with the mod's name, version and loader, and the
newest `convert-....txt` from `.universalcraft/cache`. Add `logs/latest.log` or the crash report too. Read them before you post: they
can contain your computer's user name.

**Please don't report these problems to the mods' authors.** They didn't make their mods for this.

## Play on a server

The installer also sets up a dedicated server for Minecraft 26.4:

    java -jar UniversalCraft-installer.jar --server <folder>

Every player needs the same version of the UniversalCraft loader as the server, and the server's mods. The steps are in
[docs/server.md](docs/server.md). Joining is tested with a server and one player on the same computer.

## Uninstall

- **Prism Launcher:** delete the instance, or remove "UniversalCraft" on its Version page.
- **Minecraft Launcher:** delete the installation in the launcher. Then delete the folders in `versions` that start with `universalcraft-`, and
  `libraries/dev/universalcraft` from the Minecraft folder. Your worlds are in `universalcraft-game`: delete it only if you don't need them.

Worlds that contain blocks or items from mods lose them when you open them without those mods.

## Use it as a Fabric mod

UniversalCraft also works as a normal mod on Fabric 26.4 and 1.21.10. This way it can also convert some Fabric mods made for
other versions.

1. Put the UniversalCraft jar for your version and [Fabric API](https://modrinth.com/mod/fabric-api) in `mods`.
2. Start the game once. Put the mods to convert in the new `universalcraft` folder.
3. Start again. If anything was converted, the start stops with a message that begins with "Not a crash". Start once more to play.

It refuses mods with known problems. Put them in `universalcraft/force` to convert them anyway. The results are in
`universalcraft/report.txt`. To remove a converted mod, delete it from `universalcraft` and from `mods`, where its name starts with `uc-`.

## Write mods for UniversalCraft

You can also write a mod for UniversalCraft itself, instead of for Forge or Fabric. It uses only UniversalCraft's own API, so the same file
runs on 1.21.10 and 26.4 and nothing has to be translated.

This is a first step: full blocks, items, right-clicking with an item or on a block, block events, a creative tab and chat messages. The [guide](docs/writing-mods.md) shows how,
and [examples/first-mod](examples/first-mod) is a small mod to start from.

Players put such a mod in `mods`, like any other. When UniversalCraft runs as a Fabric mod, it goes in the `universalcraft` folder.

## Command line

    java -jar universalcraft-mc26.4-<version>-cli.jar --target 26.4 --with fabric-api.jar some-mod.jar

It needs Java 25. Run it without arguments to see all options.

## How it works

- **Names.** Every Minecraft version and loader has its own names for the game's code. UniversalCraft finds what became of each
  class, method and field a mod uses, partly by comparing the contents of both game versions.
- **Replacements.** For things that were removed or redesigned, it has its own versions that do the same with today's game. This
  includes the parts of the Forge and NeoForge APIs it supports.
- **Hooks.** Mods that change the game's own code (mixins) are moved to the matching place in the new version.
- **Data.** Recipes, loot tables, tags, models and other files are rewritten to the current format.
- **Checks.** Every reference is checked against the real game. What doesn't fit is reported, not hidden.

A mod that passes the checks can still behave wrongly if something kept its name but changed its meaning.

UniversalCraft uses Fabric Loader's code as a library to start the game and to load Fabric mods.

## Plans

- More mods, loaders and Minecraft versions.
- More that mods written for UniversalCraft can do: block shapes, food and tools, recipes, screens and more events.

## Build

    gradlew build

You need Java 25. The jars for 1.21.10 are written to `build/libs`, those for 26.4 to `fabric-26/build/libs`, and the loader to `loader/build/libs`. `build/libs` also gets the API jar for writing mods. The build downloads game files to
`.gradle/games`; use `-Pgames=<folder>` for another place.

## Licence

UniversalCraft is free software under the [GNU Lesser General Public License 2.1](LICENSE). Code and libraries by others are listed in
[THIRD-PARTY.md](THIRD-PARTY.md).

Mods keep their own licences. Don't share translated copies of a mod without its author's permission.

UniversalCraft is not an official Minecraft product. It is not approved by or associated with Mojang, Microsoft, Fabric, Forge, NeoForge or the
authors of the mods named here.
