# Better Questing, ported

A port of [Better Questing](https://github.com/Funwayguy/BetterQuesting) and its
[Standard Expansion](https://github.com/Funwayguy/StandardQuestingPack) by Funwayguy to current Minecraft versions. It
is not affiliated with the original project. Please report problems here and not there.

**Status:** quests can be read, completed and claimed on a Fabric 1.20.4 or NeoForge 1.21.1 server with Minosoft as the client. See the [plan](PORTING.md).

- `core/` holds the quests, their rules, files and messages, without Minecraft.
- `fabric/` is the mod for a Fabric 1.20.4 server and `neoforge/` the one for NeoForge 1.21.1. Both share the code in
  `server/`. They read the quest book from `config/betterquesting/DefaultQuests.json` and the progress from the world, as
  the original did. Players without the mod can join.
  Run Gradle on Java 21: `neoforge/` needs it, and the Fabric game tests do not run on Java 25.
- `docs/mappings/` has [item mappings](docs/mappings/README.md). Items of other mods need an entry in
  `config/betterquesting/item_mappings.json`, because their names changed since 1.12.
- `gui/` holds the original screens and themes. They draw through a small interface, so that any client can show them.
  The port starts with its own theme, Midnight. The original ones are still in the theme list.
- `minosoft/` shows them in [Minosoft](https://github.com/jrepp/Minosoft), see its [README](minosoft/README.md).

- `original/` is the original source for Minecraft 1.12.2, unchanged.
- The branches `original/better-questing` and `original/standard-expansion` hold it with its full history.

Released under the [MIT License](LICENSE), like the original. Copyright (c) 2019 Funwayguy for the original work.
