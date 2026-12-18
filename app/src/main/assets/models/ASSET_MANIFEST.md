# NightMare Party: Blackwood Coast — External 3D GLB Asset Drop-In Manifest

This directory is automatically scanned at runtime by `GlbLoader` / `ModelAssetRegistry`.
If a `.glb` (binary glTF 2.0) file matching one of the names below is placed in `app/src/main/assets/models/`,
the engine automatically loads the external rigged 3D model, PBR textures (`baseColor`, `normal`, `metallicRoughness`),
skeleton, and animation clips in place of the built-in sculpted 3D skeletal rig.

## Required Killer 3D Models (Optional External Upgrades)
- `michael_myers.glb` — Episode 1 & 10 (Hollow Mask / Silent Stalker)
- `jason_voorhees.glb` — Episode 2 & 10 (Sudden Ambush)
- `freddy_krueger.glb` — Episode 3 & 10 (Slow Pursuit)
- `chucky.glb` — Episode 4 & 10 (Stitched Doll)
- `the_nun.glb` — Episode 6 & 10 (Valak)
- `pennywise.glb` — Episode 7 & 10 (Psychological Terror)
- `ghostface.glb` — Episode 8 & 10 (Intelligent Hunter)
- `art_the_clown.glb` — Episode 9 & 10 (Terrifier Silent Mime)
- `bloody_santa_art.glb` — Episode 5 / Bonus (Silent Night Santa Art)
- `leatherface.glb` — Bonus / Survival (Chainsaw Charger)
- `annabelle.glb` — Bonus / Survival (Possessed Doll)

## Survivor Models
- `ethan_vance.glb` — Male Investigator
- `claire_vance.glb` — Female Investigator

## Expected glTF 2.0 Specifications
- Up axis: `+Y`, Forward axis: `+Z`, Floor contact at `y = 0.0`
- Max skin joints: `20`
- Recommended animation clip names: `IDLE`, `WALK`/`PATROL`, `STALK`, `CHASE`/`RUN`, `ATTACK`/`JUMPSCARE`, `DOOR_SIEGE`, `STUNNED`
