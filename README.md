# Hunter's Wrath

A Paper **1.21.11** plugin adding *Hunter's Wrath*, a netherite axe built around a broken,
static-looking black-and-white particle identity.

> Forged for the relentless hunter.
> A mighty axe that strikes with savage force.
> Its edge grows deadlier with every hunt,
> and no beast can escape its wrath.
>
> *"The hunt ends when the blood runs cold."*

## Build

Requires JDK 21 and Maven.

```bash
mvn clean package
```

The plugin lands at `target/HuntersWrath-1.0.0.jar`. Drop it in `plugins/` and restart.

## Commands

| Command | Permission | Description |
| --- | --- | --- |
| `/hunterswrath give [player]` | `hunterswrath.give` (op) | Spawns the axe. Aliases: `/hw`, `/wrath`. |
| `/hunterswrath reload` | `hunterswrath.reload` (op) | Re-reads `config.yml` live. |

## The kit

### Passive aura

While the axe is in the main hand it constantly sheds hard-edged **square** particle bursts
that snap into place and flicker out rather than orbiting smoothly. Roughly 86% are pure
black DUST, the rest an off-white `220,220,215`, reading as fragments breaking off the
weapon. Bursts are weighted toward the arms, shoulders and legs, and a share of them drift
downward before dying. Every few seconds nearby players roll a small chance to flicker with
Darkness from the pressure.

The aura dims right after an ability fires and brightens as the cooldowns recharge; Ruin
stacks make it denser and heavier.

### Ravage — right click

The axe is hauled overhead for a short wind-up, then driven down into the ground ahead of
you. Everything nearby is damaged and thrown outward, hardest at the point of impact. Black
debris tears out of the floor in a jagged arc with warm-white shards cutting through it, and
a black-and-white ring expands outward before collapsing back into the axe over a deep,
distorted impact.

### Fear of the Hunt — sneak + right click a target

Hangs a dense black mark over the target that follows them for several seconds. While
marked they are heavier: Slowness plus a `JUMP_STRENGTH` attribute modifier cutting jump
height. Your axe hits against them deal bonus damage and burst larger impact particles, and
each landed hit adds another layer of weight (more particles, more bonus damage).

- **Mark expires:** the stored weight caves in, knocking them back with Slowness.
- **Target dies while marked:** the burden detonates immediately in one large
  black-and-white explosion, scaled by the layers stacked on them.

### Deadly Pursuit — offhand key (`F` by default)

The swap-hand input is consumed, so the axe is never moved to the offhand. You launch a
short distance in the direction you are facing and crash back down. The landing sends a
circular shockwave out: damage, knockback, Slowness and Weakness for everyone caught,
black columns firing vertically off the floor, warm-white fragments skidding outward, and a
cracked scar of particles left at the centre for a few seconds. The caster is immune to
their own shockwave.

### Hex: Mark of the Hunt (passive) and Bloodlust (execution)

Every landed axe hit builds one **Ruin** stack, up to 5, shown on the action bar. Each stack
thickens the aura and lengthens the particle trail left by your swings. At 5 stacks the axe
flashes black and warm-white and the aura turns visibly unstable.

Your next landed hit then spends all 5 stacks on **Bloodlust**: a downward execution strike
that detonates out of the target, heavily damaging and knocking back everything nearby.
Several waves of black particles crawl outward along the ground, snap back toward the
target, and are answered by one enormous warm-white burst over a deep, distorted impact.

Missing a swing, or waiting too long between hits, collapses the accumulated weight in a
burst of black particles and resets the stacks. Bloodlust has no cooldown of its own — it
only needs the stacks rebuilt.

### Cooldowns and impact glitch

Ravage, Fear of the Hunt and Deadly Pursuit sit on ~11-14 second cooldowns (configurable).
Every activation also flashes black-and-white fragments directly over your own model for a
couple of ticks paired with a very brief Darkness flicker on your own screen, and rolls a
chance to flicker Darkness on nearby players.

## Configuration

Everything — damage, radii, cooldowns, particle density, the three palette colours, mark
duration, stack decay — lives in `config.yml` and is reloadable with `/hunterswrath reload`.

## Layout

```
com.wyattk.hunterswrath
├── HuntersWrathPlugin   entry point, shared state
├── Settings             typed snapshot of config.yml
├── WrathItem            item construction and detection
├── ability/             Ravage, FearOfTheHunt, DeadlyPursuit, Bloodlust
├── combat/AbilityDamage shockwave damage, falloff, knockback, re-entrancy guard
├── fx/                  Fx (particle geometry), Flicker (Darkness), Sfx (sound stacks)
├── listener/            input to abilities, hit handling
├── state/               cooldowns, Ruin stacks, Hunt marks
└── task/AuraTask        passive aura, Ruin readout, ambient Darkness
```
