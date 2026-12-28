# Writing a mod for UniversalCraft

A mod written for UniversalCraft is one jar that uses only UniversalCraft's own API. The same file runs on Minecraft
1.21.10 and 26.4 and is not translated. There is no Minecraft, Fabric or Forge code to download.

This is the first step of the API. It is small on purpose: what is in it will stay, so it grows slowly.

## What you need

- A JDK, version 21 or newer.
- `universalcraft-api-<version>.jar` from the [Releases page](https://github.com/crazychicken0/universalcraft/releases). The
  `-sources.jar` beside it shows the descriptions in your editor.
- Gradle, or the `gradlew` script of this repository.

## Start from the example

[`examples/first-mod`](../examples/first-mod) is a complete mod: a ruby that turns stone into a lamp, and the lamp,
which hands out rubies when you right-click it.

1. Copy the folder.
2. Put the API jar in its `libs` folder.
3. In that folder, run `gradle build`. Or, from this repository:

       gradlew -p examples/first-mod build -Papi=<full path to universalcraft-api-<version>.jar>

4. Your mod is `build/libs/first-mod-1.0.0.jar`.

## The parts of a mod

    src/main/resources/universalcraft.mod.json    who the mod is
    src/main/java/...                             its code
    src/main/resources/assets/<id>/textures/...   its pictures
    src/main/resources/assets/<id>/lang/en_us.json its names

### universalcraft.mod.json

```json
{
  "schema": 1,
  "id": "first_mod",
  "version": "1.0.0",
  "main": "com.example.firstmod.FirstMod",
  "name": "First Mod",
  "description": "A ruby and a lamp that hands them out.",
  "authors": ["you"],
  "license": "CC0-1.0",
  "depends": { "other_mod": ">=1.0" }
}
```

`schema`, `id`, `version` and `main` are required. The id is 2 to 64 lower case letters, digits, `_` or `-`, and starts
with a letter. `depends` names other mods and the versions you need: `">=1.0"`, `">=1.0 <2.0"` or `"*"`. A mod whose
needs are not met is not started, and the log says why. Don't put `universalcraft` there: its own version number does
not tell which API it has. `schema` does that.

A mistake in this file leaves this mod out, with one line in the log that names the jar and the field.

### The start class

`main` names a public class with a public constructor without arguments that implements `UMod`:

```java
public final class FirstMod implements UMod {
    @Override
    public void start(UModContext mod) {
        String ruby = mod.registerItem("ruby", new UItemSettings().maxStack(16));
        String lamp = mod.registerBlock("ruby_lamp", new UBlockSettings()
                .strength(0.6f).light(12).sound(USound.GLASS)
                .onUse(use -> use.level().dropItem(use.pos().plus(0, 1, 0), ruby, 1)));
    }
}
```

`start` runs once, on the client and on a dedicated server. Register only there. If it throws, the game stops and the
log names your mod.

`registerItem` and `registerBlock` return the full id, such as `first_mod:ruby`. Ids are how you name blocks and items
everywhere in the API. A name without a colon, such as `stone`, means one of the game's own. The game renames a few of
its blocks and items between versions, and such an id then only works on some of them.

### Events

```java
mod.listen(UBlockBreakEvent.class, event -> {
    if (event.state().isBlock("stone")) event.setCancelled(true);
});
mod.listen(UBlockPlaceEvent.class, event -> { });
```

Both are about players changing the world and fire on the server only. A listener that throws is named in the log with
your mod's id, and the game treats it as it treats any error there: it usually stops.

### Right-clicking your block

`onUse` is given a `UBlockUse`, with `level()`, `pos()`, `state()` and `player()`.

### Right-clicking with your item

```java
mod.registerItem("ruby", new UItemSettings().onUse(use -> {
    if (use.pos() == null) use.player().sendMessage("Clicked in the air");
    else use.shrink(1);
}));
```

It happens when a player right-clicks with the item, in the air or on a block, on the server only. The `UItemUse` has:

- `level()` and `player()`;
- `itemId()`, the full id of the item, so that one handler can serve several items;
- `pos()`, the block that was clicked, or `null` for a click in the air (and always in adventure mode, where items may not change blocks);
- `shrink(count)`, which uses up that many of the item from the hand that clicked. A player in creative keeps them.

A block with something of its own to do, such as a chest that opens or your own block with `onUse`, comes first, and
the item then does nothing, unless the player sneaks.

### Which side you are on

The server decides what happens in a world; each player's game only shows a copy. Block use, item use and both events run on the
server. `setBlock` and `dropItem` do nothing on a client and answer `false`. The Javadoc of each method says where it
works.

### Positions and worlds

A position never changes, so you can keep it. `UPos.of(x, y, z)` makes one from numbers, and `pos.plus(0, 1, 0)` is the
one above.

### Pictures and names

Put square PNG files (16 by 16 is usual) here:

- `assets/<id>/textures/item/<name>.png` for an item;
- `assets/<id>/textures/block/<name>.png` for a block, shown on all six sides.

UniversalCraft makes the model files from them. If your jar has its own model or block state file, yours is used, but it
is then in the game's format, which can change between versions.

Names go in `assets/<id>/lang/en_us.json`:

```json
{ "item.first_mod.ruby": "Ruby", "block.first_mod.ruby_lamp": "Ruby Lamp" }
```

Your items and blocks are in a creative tab of their own, named after your mod (`name` in `universalcraft.mod.json`,
else its id), in the order you registered them, with the first as its icon. The tab needs Fabric API.

A block broken in survival drops itself. A loot table in `data/<id>/loot_table/blocks/<name>.json` replaces that.

## Running your mod

- **UniversalCraft loader:** put the jar in `mods`.
- **UniversalCraft as a Fabric mod** (with Fabric API): put the jar in the `universalcraft` folder. The first start stops
  with a message that begins with "Not a crash". Start again. To remove the mod, delete it from `universalcraft` and
  the file starting with `uc-` from `mods`.

Build with `--release 21` (the example does), or the mod won't load on 1.21.10.

## What is not possible yet

- No say over the creative tab (see below): its name, icon and order are fixed.
- Only full cube blocks with the same picture on every side. No shapes, directions, block states or stored data.
- No tools needed to mine a block: any block breaks by hand.
- No food, tools or armour. An item can answer a right-click, but not a left-click or being held.
- No recipes through the API. A recipe file can be shipped, but its format differs between game versions.
- No entities, world generation, screens, commands, key bindings, networking or config files.
- No events other than block break, block place, crop growth and mob griefing.
- No jars inside your jar: everything your mod needs must be in it, as classes.
- One jar per mod id. On the Fabric mod route, delete the old `uc-` file from `mods` when your jar's file name changes.

Calling Minecraft, Fabric or Forge classes directly from such a mod is not supported: the jar is not translated, so it
would break on other versions.
