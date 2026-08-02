# ⚡ Speedsters

A Speed Force movement plugin for **Paper 1.21.11**. Grant a player powers, and the
longer they sprint the faster and more ridiculous they get — lightning trails, running
across oceans, running up walls, and phasing straight through them.

Built against `io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT`, Java 21.

## The core idea: charge

Nothing here is a toggle. Everything scales off **charge**, which builds while you sprint
and decays the moment you stop. A standing start feels normal; four seconds into a sprint
you're a gold streak that can't be caught. Higher tiers charge faster.

Charge is spent from a **Speed Force** meter (the boss bar). Run it dry and you burn out:
powers cut off, slowness kicks in, and you have to recover before you get them back.
Set `energy.enabled: false` in the config for unlimited powers.

## Powers

| Power | Default tier | How it works |
|---|---|---|
| Speed scaling | 1 | Speed effect scales with charge and tier; a small forward push at high charge. |
| Lightning trail | 1 | Coloured afterimages behind you, sparks at high charge. |
| Sonic boom | 1 | Shockwave ring + warden boom the moment you hit full charge. |
| Water running | 2 | Sprint across water instead of sinking. Sneak to drop in on purpose. |
| Wall running | 3 | Sprint into a wall mid-air to run up it. Grip fades the longer you hang on. |
| Phase dash | 4 | Vibrate through solid blocks and come out the other side. |
| Fall immunity | 4 | No fall damage while charged. |
| Ceiling running | 5 | Full charge under a solid roof lets you run along it. |

**Phase dash** is bound to the swap-hands key (**F**) by default. Change it to
`DOUBLE_SNEAK` in the config if you'd rather keep F. It won't take you through blocks on
the blacklist (bedrock, barriers, obsidian and friends by default), so it can't be used to
punch into a claimed vault.

## Tiers

Tiers 1–5: *Initiate → Streak → Blur → Sonic → Speed Force Conduit*. Players level up by
running distance while charged (500 / 1500 / 4000 / 10000 blocks by default), or an admin
sets the tier directly. Set `progression.enabled: false` to make tiers admin-only.

## Commands

Aliases: `/sp`, `/flash`

| Command | Permission | Description |
|---|---|---|
| `/speedster info [player]` | — | Tier, progress, and which powers are unlocked. |
| `/speedster trail <colour>` | `speedsters.trail` | gold, crimson, azure, violet, emerald, frost, void, blaze. |
| `/speedster toggle` | — | Turn your own powers on/off. |
| `/speedster give <player> [tier]` | `speedsters.admin` | Grant powers. |
| `/speedster take <player>` | `speedsters.admin` | Revoke powers. |
| `/speedster tier <player> <1-5>` | `speedsters.admin` | Set a tier. |
| `/speedster list` | `speedsters.admin` | Every speedster on record. |
| `/speedster reload` | `speedsters.admin` | Reload `config.yml`. |

`speedsters.use` (default: true) gates whether a granted speedster's powers actually run —
revoke it to suspend powers server-wide or per-group without wiping anyone's progress.

## Build

```bash
./gradlew build
```

The jar lands in `build/libs/Speedsters-1.0.0.jar`. Drop it in `plugins/` and restart.

Player data lives in `plugins/Speedsters/players.yml` (autosaved every 5 minutes and on
shutdown); settings live in `plugins/Speedsters/config.yml`.

## Server notes

- Speed is applied as a scaled potion effect rather than raw attribute edits, so the
  vanilla movement checks stay happy. If you still see rubber-banding on a strict setup,
  raise `moved-too-quickly-threshold` in `paper-world-defaults.yml`, or turn
  `speed.momentum-push` down.
- Wall and ceiling running push players upward in mid-air, which normally trips the flight
  check, so speedsters are granted allow-flight while their powers are active. Actually
  flying with it is blocked, and the original value is restored when powers end.
- Add world names to `disabled-worlds` to keep powers out of hubs, arenas or minigames.
