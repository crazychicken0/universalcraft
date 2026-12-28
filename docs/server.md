# A UniversalCraft server (Minecraft 26.4)

## What you need

- Java 25.
- `UniversalCraft-installer.jar`.
- An internet connection for the setup and for the first start.

## Set it up

    java -jar UniversalCraft-installer.jar --server <folder>

This writes the loader into the folder, downloads its libraries and Mojang's server (each file is checked against
its hash), and writes `start.bat`, `start.sh`, `user_jvm_args.txt` and an empty `mods` folder.

Start the server with `start.bat` (Windows) or `./start.sh` (Linux). Set the `JAVA` variable if `java` is not Java 25.

The first start stops and writes `eula.txt`. Read [Minecraft's EULA](https://aka.ms/MinecraftEULA); if you accept it,
set `eula=true` in that file and start again.

`server.properties` is Minecraft's own file. Its white list is on by default: add your players in the server console
with `whitelist add <name>`, or set `white-list=false`.
With `online-mode=false` the command may not match the player: in our test `whitelist add Tester` saved the name in
lower case and the player Tester was refused, while a player named in lower case got in.

Memory is set in `user_jvm_args.txt` (2 GB to begin with).

## Add mods

Put the mod files in the `mods` folder and start the server. Forge and NeoForge mods are converted at start, as in the
game. UniversalCraft and Fabric API are already in the loader: do not add them.

A mod with known problems is **left out**, and the log says so (`... is NOT loaded: N problem(s)`). To load such mods
anyway, remove the `#` before `-Duc.loadAnyway=true` in `user_jvm_args.txt`. Parts of them may not work.

## What every player needs

- The UniversalCraft loader of the **same version** as the server, for Minecraft 26.4 (installed with
  `UniversalCraft-installer.jar`).
- The server's mod files in their own `mods` folder.
- If UniversalCraft asks at start about mods with known problems: choose to load them.

A player whose game does not fit is told why when the server has mods: another loader version, missing mods, or a
game without UniversalCraft (this includes UniversalCraft 0.5.2 and older).

## Update the server

1. Stop the server.
2. Run the new installer on the same folder: `java -jar UniversalCraft-installer.jar --server <folder>`.
3. Start it again.

The installer replaces the loader, the libraries and the start scripts. It keeps your worlds, `mods`,
`server.properties`, `eula.txt` and `user_jvm_args.txt`. Every player then has to install the same new version.
