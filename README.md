# Test builds (not public)

`NeoJenny-neoforge-1.21.1-1.1.3-TEST.jar`: the public **1.21.1** v1.1.3 with one fix: in the Kobold mating press the
meter now fills while Shift is held, so the scene can be finished (before, it rose about once every 30 seconds and the
scene effectively never ended). Needs NeoForge 21.1.242 or newer for 1.21.1; GeckoLib 4.9.3 is bundled. Built from
branch `port/1.21.1` (one commit on top of `main`; `main` itself is unchanged). Not on the website.

`NeoJenny-neoforge-1.21-1.1.3-TEST.jar`: v1.1.3 ported to **Minecraft 1.21** (not 1.21.1). Needs NeoForge 21.0.167 or
newer for 1.21; GeckoLib 4.5.8 is bundled. Built from branch `port/1.21`. Not on the website yet.

`NeoJenny-neoforge-1.20.6-1.1.3-TEST.jar`: v1.1.3 ported to **Minecraft 1.20.6**. Needs NeoForge 20.6.144 or newer for
1.20.6; GeckoLib 4.5.4 is bundled. Built from branch `port/1.20.6`. Not on the website yet.

`NeoJenny-neoforge-1.20.4-1.1.3-TEST.jar`: v1.1.3 ported to **Minecraft 1.20.4**. Needs NeoForge 20.4.253 or newer for
1.20.4 (Java 17 is enough); GeckoLib 4.4.4 is bundled. Built from branch `port/1.20.4`. Not on the website yet.

`NeoJenny-forge-1.20.1-1.1.3-TEST.jar`: v1.1.3 ported to **Minecraft 1.20.1**. Built against NeoForge 47.1.106 for
1.20.1, which is the Forge 47.1 line, so it should also load on Forge 47.1+ for 1.20.1 (Java 17); GeckoLib 4.8.6 is
bundled (a GeckoLib 4.8.6 or newer 4.x already in the pack is used instead). Built from branch `port/1.20.1`. Not on the website yet. Rebuilt with three fixes: the wand's active look and Luna's cast rod show again,
any GeckoLib 4.x from 4.8.6 up is accepted, and getting off a flying Galath puts you on the ground instead of
dropping you from her height.

`NeoJenny-neoforge-1.21.4-1.1.3-TEST.jar`: v1.1.3 ported to **Minecraft 1.21.4**. Needs NeoForge 21.4.161 or newer for
1.21.4; GeckoLib 4.8.5 is bundled. Built from branch `port/1.21.4`. Not on the website yet.

`NeoJenny-neoforge-1.21.5-1.1.3-TEST.jar`: v1.1.3 ported to **Minecraft 1.21.5**, the first build on GeckoLib 5. Needs
NeoForge 21.5.101 or newer for 1.21.5; GeckoLib 5.1.0 is bundled. Built from branch `port/1.21.5`. Not on the website
yet.

`NeoJenny-neoforge-1.21.8-1.1.3-TEST.jar`: v1.1.3 ported to **Minecraft 1.21.8** (built for 1.21.8 only; 1.21.6 and
1.21.7 are untested). Needs NeoForge 21.8.57 or newer for 1.21.8; GeckoLib 5.2.2 is bundled. Built from branch
`port/1.21.8`. Not on the website yet.

`NeoJenny-neoforge-1.21.11-1.1.3-TEST.jar`: v1.1.3 ported to **Minecraft 1.21.11**. Needs NeoForge 21.11.48 or newer for
1.21.11; GeckoLib 5.4.6 is bundled. The girls are drawn by the mod's own bone walk on this version (GeckoLib 5.4
reworked its renderer), so look closely at armour colours, Kobold tints, transparency, jiggle and custom models. The
payment arm now uses the player's own arm in a forward pose instead of a separately drawn arm. Built from branch
`port/1.21.11`. Not on the website yet. Rebuilt with two fixes: the girls no longer get Minecraft's per-face shading (it drew a black disc on
Jenny's trousers, dark seams and grey/purple patches on pink parts), and bones no longer jump far past their keyframes
(blank faces in scenes, goblin eyes flying off, spinning).

`NeoJenny-neoforge-26.3-1.1.3-TEST.jar`: v1.1.3 ported to **Minecraft 26.3**. Needs NeoForge 26.3.0.118 or newer for
26.3 and Java 25; GeckoLib 5.5.6 is bundled (not 5.5.7, which made girls spin after walking up and threw goblin eyes and
the scene heart out of place). Galath bindings and Kobold tribes saved by an older version are not carried
over into a 26.3 world (the saved-data files were renamed). Rebuilt with the fix for a crash when opening the wardrobe (wand) or the
potion form picker. Built from branch `port/26.3`. Not on the website yet. Rebuilt with two fixes: the girls no longer get Minecraft's per-face shading (it drew a black disc on
Jenny's trousers, dark seams and grey/purple patches on pink parts), and bones no longer jump far past their keyframes
(blank faces in scenes, goblin eyes flying off, spinning).

`NeoJenny-neoforge-26.2-1.1.3-TEST.jar`: v1.1.3 ported to **Minecraft 26.2**. Needs NeoForge 26.2.0.95 or newer for
26.2 and Java 25; GeckoLib 5.5.6 is bundled (5.5.7 made girls spin after walking up and threw goblin eyes and the scene
heart out of place; 5.5.8 cannot read three of the animation files). Galath bindings and Kobold
tribes saved by an older version are not carried over into a 26.2 world (the saved-data files were renamed). Built from
branch `port/26.2`, rebuilt with the fix for a crash when opening the wardrobe (wand) or the potion form picker. Not on
the website yet. Rebuilt with two fixes: the girls no longer get Minecraft's per-face shading (it drew a black disc on
Jenny's trousers, dark seams and grey/purple patches on pink parts), and bones no longer jump far past their keyframes
(blank faces in scenes, goblin eyes flying off, spinning).

`NeoJenny-neoforge-26.1.2-1.1.3-TEST.jar`: v1.1.3 ported to **Minecraft 26.1.2** (not 26.1). Needs NeoForge 26.1.2.130
or newer for 26.1.2 and Java 25; GeckoLib 5.5.3 is bundled (on launch NeoForge may warn that GeckoLib itself uses the old
`logoFile` property; that is GeckoLib's, not this mod's). Galath bindings and Kobold tribes saved by an older version are
not carried over into a 26.1.2 world (the saved-data files were renamed). Built from branch `port/26.1.2`. Not on the
website yet. Rebuilt with two fixes: the girls no longer get Minecraft's per-face shading (it drew a black disc on
Jenny's trousers, dark seams and grey/purple patches on pink parts), and bones no longer jump far past their keyframes
(blank faces in scenes, goblin eyes flying off, spinning).
