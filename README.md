# Tides of Bushcraft

Camp beds and stick-and-leaf shelters for the Tides of Calm pack (Minecraft 1.21.1, NeoForge). Built by hand in the world, from things already in the game. The mod adds no items.

## Beds

Sneak and right-click the ground with a stick to peg out a camp bed (it faces away from you), then keep right-clicking it:

| Bed | Then add |
|---|---|
| Bough bed | 4 sticks (pegs), 8 leaf blocks |
| Bushcraft bed | 16 sticks, 4 leaf clutter, 6 leaf blocks / ferns / grass / straw |
| Raised bushcraft bed | 4 sticks, 4 string, then 20 more sticks, 4 leaf clutter, 6 tops |

- **Hide cover:** right-click a finished bed with a Leather Works rawhide; sneak-click with an empty hand to take it back.
- Beds never set your spawn.
- Leaves wear out in days (bough 1, bushcraft 2, raised 3; twice as fast wet; a bough bed decomposes). Add fresh leaves to top it up.
- Rain soaks a bed with nothing over it, and a wet bed is colder. A lit campfire within 5 blocks helps it dry and adds warmth.
- With Legendary Survival Overhaul, a bed's warmth adds to body temperature while you lie in it, and you wake as warm or cold as the night was.

## Shelters

Right-click a finished bed with sticks. Standing beside it starts a **lean-to** with its back to you (24 sticks, 16 leaf blocks). Standing at an end starts a **debris hut** that opens towards you (30 sticks, 24 leaf clutter or leaf blocks). A finished shelter keeps the bed dry.

## Building

`python fetch_libs.py` fills `libs/` with the pack's jars, then `./gradlew build`.
