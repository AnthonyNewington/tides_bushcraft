# Tides of Bushcraft

Camp beds and stick-and-leaf shelters for the Tides of Calm pack (Minecraft 1.21.1, NeoForge). Built by hand in the world, from things already in the game. The only material item added is Leaf Litter, shared by fallen-leaf sources.

## Beds

Leaf blocks and leaf litter can be mixed in every leaf stage: bough bedding, frame fill and tops, shelter covering, and bed top-ups. Other top materials still work.

All building is **sneak + right-click**. A plain right-click on a finished bed sleeps in it.

Sneak-right-click the top of the ground with a stick to peg out a camp bed (it faces away from you), then sneak-right-click the bed with each material. The action bar says what's next.

| Bed | After the 4 stick pegs |
|---|---|
| Bough bed | 8 leaf blocks |
| Bushcraft bed | 12 more sticks, 4 leaf clutter, 6 leaf blocks / ferns / grass / straw |
| Raised bushcraft bed | 4 string, 20 more sticks, 4 leaf clutter, 6 tops |

- **Upgrades:** sticks on a finished bough bed start a bushcraft bed (the bough mattress disappears, dropping half its leaves and sticks; refunded sticks are deducted from the frame, and new bedding is required); string on a finished bushcraft bed starts a raised one.
- **Hide cover:** a Leather Works rawhide on a finished bed; sneak-right-click with an empty hand to take it back.
- Beds never set your spawn.
- Leaves wear out in days (bough 1, bushcraft 2, raised 3; twice as fast wet; a bough bed decomposes). Fresh leaves (or ferns, grass, straw) top a bed up.
- Rain soaks a bed with nothing over it, and a wet bed is colder. A lit campfire within 5 blocks helps it dry and adds warmth.
- With Legendary Survival Overhaul, a bed's warmth adds to body temperature while you lie in it, and you wake as warm or cold as the night was.
- Leaves, clutter and plants are drawn the way the world draws that block at the bed (texture and tint of its model, seasons included). Poles take the bark of the leaves' tree.

## Shelters

Sneak-right-click the ground next to any finished bed with a stick to start a **lean-to** (24 sticks, 4 string, 16 leaf blocks or litter). Keep sneak-clicking beside it with the required materials.

A finished lean-to becomes a **debris hut** with another 6 sticks, 4 string and 8 leaf blocks or leaf litter. Its original roof half stays in place while the second half is added, leaving both ends open. Sneak-right-click the shelter itself with materials to build or upgrade it; clicking the bed only works on the bed. Existing bed upgrades, shelter materials and hides carry over.

## Gathering

Sneak-right-click leaves with an empty hand to gather one leaf block, consuming the source block. Dynamic Trees leaves give their original tree's leaf block. Sneak-right-click a Regions Unexplored fallen-leaf block to gather the shared Leaf Litter item. Both respect the server's block-break cancellation event.

**Ground litter:** hold Shift + right-click with an empty hand over visible Rustling Leaves litter for six seconds to gather one Leaf Litter item. Each item removes 24 loose leaves. Shift + right-click with a hoe rakes scattered leaves towards a pile first (Rustling Leaves' existing behaviour). Pausing or moving to a different block resets gathering. Actual RU litter blocks also take six seconds. Both sides need this Bushcraft build; decorative litter requires Rustling Leaves on the client. Exact decorative stock is client-attested, so this is intended for trusted-client playtesting.

## Current validation

The development jar builds successfully. Visual continuity, gathering and save/reload still need in-game testing. A restart is required because this build registers a new item. Do not replace the jar while Minecraft is running.

## Building

`python fetch_libs.py` fills `libs/` with the pack's jars, then `./gradlew build`.

## Temporary shelter and tents

Shelters need string lashings after their sticks and before their foliage: 4 for a lean-to, 8 total for an A-frame. Existing shelters need these lashings added too.

Fresh leaf cover reduces rain reaching the bed by at most 25% (lean-to) or 40% (A-frame), adding at most 0.75 or 1.5 warmth. Both decline with damage, missing lashings and dampness. Leaves wear out over one dry Minecraft day, faster in rain and wind. Four foliage repairs renew worn covering; each stick repairs one eighth of frame wear. Dry frames last around four unattended days; storms can collapse them sooner. Collapse removes the shelter and leaves the bed in place.

Sneak-click the shelter with leaves/litter to refresh its cover or sticks to repair its frame. Repairs have priority over upgrading a damaged lean-to. The shelter visibly thins, browns and loses frame pieces as it wears. A campfire helps it dry.

Simply Tents canvas overhead provides lasting full rain protection for the camp bed and up to 4 warmth through Legendary Survival Overhaul. Standing under tent canvas also gains warmth in cold conditions, without adding heat beyond the comfortable range. Canvas needs no daily leaf repairs. This does not change tent recipes.

PAE supplies local rain and wind. Camp beds join its machine-replay allowlist so the same self-contained decay tick runs through missed days and slept nights under historical weather. No items are emitted by collapse. The decay regression runner executes as part of `gradlew build`; actual in-game tent coverage, weather and catch-up still need playtesting.

After each night slept in a camp bed, add fresh bedding before sleeping again: 8 leaves/litter for a bough bed, 6 for a framed bed (its other top materials also work). Shelters slowly shed cosmetic leaf flakes matching their covering.
