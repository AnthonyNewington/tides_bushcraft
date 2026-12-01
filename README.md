# Tides of Bushcraft

Camp beds and stick-and-leaf shelters for the Tides of Calm pack (Minecraft 1.21.1, NeoForge). Built by hand in the world, from things already in the game. The mod adds no items.

## Beds

All building is **sneak + right-click**. A plain right-click on a finished bed sleeps in it.

Sneak-right-click the top of the ground with a stick to peg out a camp bed (it faces away from you), then sneak-right-click the bed with each material. The action bar says what's next.

| Bed | After the 4 stick pegs |
|---|---|
| Bough bed | 8 leaf blocks |
| Bushcraft bed | 12 more sticks, 4 leaf clutter, 6 leaf blocks / ferns / grass / straw |
| Raised bushcraft bed | 4 string, 20 more sticks, 4 leaf clutter, 6 tops |

- **Upgrades:** sticks on a finished bough bed start a bushcraft bed (the boughs are set aside and go back on as its top once the frame and clutter are in); string on a finished bushcraft bed starts a raised one.
- **Hide cover:** a Leather Works rawhide on a finished bed; sneak-right-click with an empty hand to take it back.
- Beds never set your spawn.
- Leaves wear out in days (bough 1, bushcraft 2, raised 3; twice as fast wet; a bough bed decomposes). Fresh leaves (or ferns, grass, straw) top a bed up.
- Rain soaks a bed with nothing over it, and a wet bed is colder. A lit campfire within 5 blocks helps it dry and adds warmth.
- With Legendary Survival Overhaul, a bed's warmth adds to body temperature while you lie in it, and you wake as warm or cold as the night was.
- Leaves, clutter and plants are drawn the way the world draws that block at the bed (texture and tint of its model, seasons included). Poles take the bark of the leaves' tree.

## Shelters

Sneak-right-click the ground next to a finished bed with a stick:
- **beside** the bed starts a **lean-to** with its back on that side (24 sticks, 16 leaf blocks);
- **at an end** starts a **debris hut** opening at that end (30 sticks, 24 leaf clutter or leaf blocks).

A finished lean-to becomes a debris hut with more sticks: sneak-right-click the ground under or around it (or the bed beneath, unless that's a bough bed). Its sticks and leaves count towards the hut. A finished shelter keeps the bed dry.

## Building

`python fetch_libs.py` fills `libs/` with the pack's jars, then `./gradlew build`.
