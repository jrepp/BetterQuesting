# Porting plan

**Goal:** the same mod on a current Minecraft version: the same screens, the same data model and the same files. Existing
quest books and player progress have to keep working.

## What we port

| Part | Version | Commit |
| --- | --- | --- |
| Better Questing | 3.5.329 | `414be1e` |
| Standard Expansion | 3.4.173 | `93c076f` |

The source of the first says 3.5.327. Its classes, art and language files match the released 3.5.329 JAR by name, and
the art and language files also match by content.

## Rules

1. **Stay close to the original.** Keep its packages, class names, IDs, file format and behavior. Port a class rather than
   write a new one.
2. **Explain each difference** in the commit that makes it. Good reasons are a changed Minecraft API, a bug that loses
   data, or a security problem.
3. **Never edit `original/`.** It is there to compare with.
4. **New looks are themes.** What the original does not draw, such as progress bars, is an empty `PresetTexture` that only
   a new theme fills, so the original themes stay as they were. `gradlew :gui:homePicture` draws the home picture again.
5. **Keep the files readable both ways.** `QuestDatabase.json` and `QuestProgress.json` keep their format. Item IDs from
   1.12 are translated when they are read, and an item without a match stays in the file as a placeholder, as in the
   original.

## Size

| Part | Files | Lines |
| --- | --- | --- |
| Data, rules, server | 271 | 26,125 |
| Panel framework | 116 | 11,214 |
| Player screens and themes | 53 | 6,222 |
| Editors and tools | 47 | 7,966 |

Of the 169 files of the framework and the player screens, 34 draw directly. They use a small set of calls: matrices,
colors, textured and plain rectangles, lines, text, items and clipping. The rest work with panels and can stay almost as
they are.

## Structure

| Module | Contents | Depends on |
| --- | --- | --- |
| `core` | Data model, rules, files and messages | No Minecraft and no mod loader |
| `gui` | Panel framework, themes and screens | `core` |
| `server` | Commands, saving, items, entities and what happens in the game. Not a module: both servers compile it | `core`, Minecraft |
| `fabric` | Server for Minecraft 1.20.4: events and network | `core`, `server`, Fabric API |
| `neoforge` | Server for Minecraft 1.21.1: events and network | `core`, `server`, NeoForge |
| `minosoft` | Draws the screens and sends input | `gui`, Minosoft |

The screens live in `gui` because Minosoft cannot run classes that use the Minecraft client. A client for the original
game can be added later in the same way.

What Minecraft 1.20.4 and 1.21.1 do differently is in two classes that each server module has for itself: `Version` and
`Stacks`. Since 1.20.5 items have components instead of a tag. `Stacks` shows them to the rules as entries of one tag, so
that the rules and the files stay as they are. The game tests are shared too: `gradlew :fabric:runGametest
:neoforge:runGametest`.

## Steps

1. **Data and files.** Port the database, tasks and rewards. Done when a real quest book and progress file load and save
   again without a difference.
2. **Server.** Done when quests can be completed on a Fabric server, and a claimed reward cannot be claimed again.
3. **Screens.** Port the framework, the default theme, the home screen, the quest lines and the quest page to Minosoft.
4. **The rest for players.** Parties, notifications, loot chests and the other themes.
5. **Editors.** Last, because players do not need them.
