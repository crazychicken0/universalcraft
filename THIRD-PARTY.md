# Third-party code and data

UniversalCraft's own code is under the GNU Lesser General Public License, version 2.1 (`LICENSE`). Some of it follows
other projects, and some jars carry other projects' files. Their licences are below; the full texts that are not in
`LICENSE` are in `licenses/`, and inside the released jars in `META-INF/licenses/`.

No Minecraft code, assets or mappings are in this repository or in the released files. They are downloaded from Mojang
on the player's computer. No mods are included either.

## Code in this repository that follows other projects

| Where | From | Licence |
|---|---|---|
| `src/main/java/net/minecraftforge`, `fabric-26/src/main/java/net/minecraftforge`, and the code behind them | [Minecraft Forge](https://github.com/MinecraftForge/MinecraftForge), Copyright (c) Forge Development LLC and contributors | LGPL-2.1-only |
| `src/main/java/net/neoforged` and the code behind it | [NeoForge](https://github.com/neoforged/NeoForge), Copyright (c) NeoForged and contributors | LGPL-2.1-only |
| `loader/src/main/java/dev/universalcraft/loader/UcClassLoader.java` | [Fabric Loader](https://github.com/FabricMC/fabric-loader), Copyright 2016 FabricMC | Apache-2.0 |

The `net.minecraftforge` and `net.neoforged` classes exist so that mods built for those loaders find the names they
call. Their names and signatures are Forge's and NeoForge's. Many are written for UniversalCraft and do something else
inside; a part of them matches the original code or its messages. Files where that was found say so at the top. Treat
all of these packages as derived from Forge and NeoForge.

`src/main/resources/universalcraft/forge-extensions.txt` and `neoforge-extensions.txt` list the methods and fields
that Forge and NeoForge add to the game's classes (class, name and signature, no code). They were produced from the
Forge and NeoForge jars.

The fluid bucket masks in `fabric-26/src/main/resources/assets/forge/textures` were drawn for UniversalCraft. They sit
at Forge's file names because mods' models refer to them.

A few short classes under `dev/universalcraft/shim` do what the game did in an older version, so that old mods keep
working (for example the layout of the 1.20 sign models). They are written for UniversalCraft.

## Files inside the released jars

| File | Where | Licence |
|---|---|---|
| [Fabric API](https://github.com/FabricMC/fabric), unmodified jar | inside the loader jar | Apache-2.0 |
| [ASM](https://asm.ow2.io/), Copyright (c) 2000-2011 INRIA, France Telecom | inside the converter (`*-cli.jar`, also carried by the loader jar) | BSD-3-Clause |
| [Gson](https://github.com/google/gson), Copyright 2008 Google Inc. | inside the converter | Apache-2.0 |
| [NightConfig](https://github.com/TheElectronWill/night-config) `core` and `toml`, unmodified, by TheElectronWill; Forge ships it and mods call it | a jar of its own inside the mod jar; inside the converter | LGPL-3.0 |
| [Gradle wrapper](https://gradle.org/) | `gradlew`, `gradle/wrapper` | Apache-2.0 |

## Downloaded by the launcher, not included

[Fabric Loader](https://github.com/FabricMC/fabric-loader) (Apache-2.0), [Mixin](https://github.com/FabricMC/Mixin)
(MIT) and ASM come from maven.fabricmc.net when the game is installed. UniversalCraft uses Fabric Loader as a library.

Converting a Forge or NeoForge mod also downloads Minecraft's files from Mojang, and name tables from FabricMC and
Forge's repositories.

UniversalCraft is not affiliated with or endorsed by Mojang, Microsoft, FabricMC, Minecraft Forge or NeoForge.
Converted mods keep their own licences: do not pass them on without the author's permission.
