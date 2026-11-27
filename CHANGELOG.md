# Changelog

## 1.12.1
### Added
- In-game config screen (Mods → Necromancy → Config); changes apply immediately, no restart needed.

## 1.12.0
### Added
- Config `organ_drops`: `enabled` (turn organ drops off completely), `listMode` blacklist/whitelist, `entities` (entity ids) and `modIds` (whole mods).

### Fixed
- Organ drops now go through the normal mob drop event: they obey `/gamerule doMobLoot false` and mods/datapacks that clear or change mob drops.

## 1.11.1
### Changed
- Performance: uses ArchaicLib 1.40.0 FastRandom instead of java.util.Random, plus the 1.40.0 cached block-state / allocation-free legacy world calls. Requires ArchaicLib 1.40.0+.

## 1.11.0
Requires ArchaicLib 1.21.0+. Optional: Mutant Creatures Legacy, Helpful Villagers 1.6.0+.

### Added
- Mutant Creatures Legacy integration: body parts of the Mutant Zombie, Skeleton, Enderman and Creeper with their own models and powers (slam, leap, roar, crossbow volley, blink, scream, charged blows, pounce, last breath).
- Mutant parts play the attack animations of the real mutants: the zombie's overhead slam, roar and leap, the skeleton's backhand sweep and crossbow volley, the enderman's claw strike (arms take turns) and scream, the creeper's lunge, blast and pounce. Arms sewn onto another torso make the torso's bend themselves.
- The slam, roar and scream now hit when the animation does (after the wind-up), and the minion stands still meanwhile.
- `/minion anim <name> [tick]` (op, test helper) plays or freezes an attack animation on nearby minions; `/minion spawn` takes an optional yaw.

### Fixed
- Jerky melee swing of ordinary arms (the old formula used the head turn instead of the frame time); it now eases in and out.
- Arms and heads on a torso that bends (mutant torsos) follow the bend instead of staying where the torso was at rest.
- Bodies on Mutant Creeper legs no longer float above the legs: they sit on the hip joint between the legs, as on the real mutant.

## 1.10.0
Requires ArchaicLib 1.17.0+ (Helpful Villagers 1.4.0+ for minion workers).

### Added
- Minion guards: a minion working as a soldier or archer fights with its own altar body: its health, damage, knockback resistance and speed replace the villager's (other jobs keep the work traits). Health keeps its share when the job changes.
- Isaac's head cries tears at whatever the guard fights, on top of the sword or the bow: soldiers fight at range and in melee, archers shoot arrows and tears.
- Body part specials on every blow: cave spider parts poison, a witch head slows, a squid head blinds, iron golem arms toss foes up, enderman arms knock back hard, pig zombie arms set on fire.
- The owner is told the minion's fighting stats when it goes to work and when it is put on guard duty.
- `/minion spawn <head> <torso> <armL> <armR> <legs> [x y z]` (op, test helper; `_` for spaces in part names).

### Changed
- Minion workers never hit or cry at villagers and golems of their village.
- `/minion work|recall` is safe from RCON (runs on the server thread).


## 1.9.0
Requires ArchaicLib 1.15.0+ (Helpful Villagers 1.3.0+ for minion workers).

### Changed
- Minion workers never sleep: the dead work day and night.
- Minion workers do not flee zombies or panic; they fight back with whatever they hold (+2 base damage), never against their owner or the owner's pets.
- Zombies still ignore minion workers, unless the minion hit them first.

## 1.8.0
Requires ArchaicLib 1.14.0+.

### Changed
- Minion model rewritten: body parts are placed by their real size (legs on the ground, torso on the legs, arms at the shoulders, head on the neck), so mixed minions no longer float or clip. Cave spider parts are scaled down.
- Minions hold items in their hands (or in the mouth if they have no arms).

### Added
- Optional **Helpful Villagers** integration: sneak + empty hand on your minion to turn it into a worker villager and back; its inventory and job are kept. Body parts give work bonuses (dig speed, night work, tool wear, fortune).
- `/minion work` and `/minion recall` commands (op).
