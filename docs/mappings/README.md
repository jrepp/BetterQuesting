# Item mappings

The server reads `config/betterquesting/item_mappings.json` to find out what a saved 1.12 item is today. Vanilla items
need no entry. The files here can be used as they are or joined into one:

| File | Items |
| --- | --- |
| `mekanism-1.21.1.json` | Mekanism and Mekanism Generators 9 to 10.7. Items that are now in Additions or Tools are not in it |
| `metals-1.21.1.json` | Copper and steel ingots of other mods, as the copper of the game and the steel of Mekanism |

```json
{
  "items": [
    {"from": "mekanism:energycube", "tag": {"tier": 1}, "to": "mekanism:advanced_energy_cube", "dropTag": true}
  ],
  "ores": [
    {"ore": "ingotSteel", "tag": "c:ingots/steel"}
  ]
}
```

| Field | Meaning |
| --- | --- |
| `from`, `to` | The old and the new ID |
| `damage` | The old damage value. Without it the entry is for all that have none of their own |
| `tag` | What the saved item must have in its tag. Goes before an entry without it |
| `dropTag` | The saved tag means nothing to the new item. It is not given with rewards, and tasks do not compare it |
