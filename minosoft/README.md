# Better Questing for Minosoft

Shows the original screens in [Minosoft](https://github.com/jrepp/Minosoft). It takes the quests from a server that runs
the `fabric` or `neoforge` module. The quest book opens with the key below escape, which can be changed in the settings.

Minosoft is not published as a library, so the build needs the class path of a local build of it in a file:

```
./gradlew :minosoft:build -PminosoftClasspath=/path/to/file
```

The mod is then `minosoft/build/libs/betterquesting-minosoft.jar` and belongs in the folder `mods/pre` of Minosoft.

## Optional display icons

A launcher can mount a local resource pack and set `BQ_ICON_ROOT` to that
same directory. Its `icons.txt` lists one lowercase `namespace:item` per
line with the corresponding sprite at
`assets/betterquesting/textures/quest_icons/namespace/item.png`.
Only simple untagged, zero-damage stacks missing from the live registry
use these sprites. A border still marks the item as unavailable.
No quest progress, inventory or item resolution rules change.
