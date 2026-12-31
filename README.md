<img src="docs/logo.png" width="128" alt="AdminLogger icon">

# AdminLogger

Keeps a record of what players do on your server, in plain files you can open with any text editor. Players don't need to install it.

[Português](README.pt-BR.md)

![Minecraft 26.1.2 and 1.21.1](https://img.shields.io/badge/Minecraft-26.1.2_%7C_1.21.1-5aa83c)
![NeoForge](https://img.shields.io/badge/Loader-NeoForge-c98f14)
[![MIT license](https://img.shields.io/badge/License-MIT-6a4628)](LICENSE)

**Download:** [CurseForge](https://www.curseforge.com/minecraft/mc-mods/adminlogger) · [Modrinth](https://modrinth.com/mod/adminlogger) · [GitHub Releases](https://github.com/jonatasperaza/Minecraft-admin-logger/releases)

## Finding out who did it

Look at a block and run `/adminlogger lookup`:

```
2026-12-30 22:35:59 [Steve] opened minecraft:chest at world:minecraft:overworld x:0 y:100 z:0
2026-12-30 22:35:59 [Steve] added 5x minecraft:diamond to minecraft:chest at world:minecraft:overworld x:0 y:100 z:0
```

## What it logs

- Commands, with passwords and tokens masked
- Chat, joins, leaves and deaths
- Blocks broken and placed
- Chests and other containers: who opened them, what was added and what was taken
- Items dropped and picked up
- Game mode changes, teleports and dimension changes
- Optional: the player's inventory on death and logout

## What it won't do

- There is no rollback. It tells you what happened but doesn't undo it.
- Some modded storage doesn't use the standard container system, and its contents are not logged.

## Installation

| Minecraft | Loader | Java | Latest version |
|---|---|---|---|
| 26.1.2 | NeoForge 26.1.2.94 or newer | 25 | 2.4.0 |
| 1.21.1 | NeoForge 21.1.233 or newer | 21 | 2.4.0 |
| 1.20.1 | Forge | 17 | 2.3.1, without `lookup` |

Put the jar in the server's `mods` folder and restart. New installs log in Portuguese: for English, set `language = "en_us"` in the config and run `/adminlogger reload`.

## Commands

For operators.

| Command | |
|---|---|
| `/adminlogger lookup` | Who broke, placed or opened the block you are looking at: the last 10 events from the past 7 days |
| `/adminlogger lookup <x> <y> <z> [days]` | The same for any position, going back up to 365 days |
| `/adminlogger status` | What is on, and the full path of the logs |
| `/adminlogger stats` | Events this session, by category and player |
| `/adminlogger reload` | Reads the config again |

## Where the logs are

`logs/adminlogger/<player>/` has one file per day and category. `logs/adminlogger/_global/` has everyone together.

If you host from your own PC, for example with Essential, look inside your modpack's folder.

## Configuration

`config/adminlogger-common.toml`. The settings people change most:

| Setting | Default | |
|---|---|---|
| `language` | `pt_br` | `en_us` for English |
| `logFormat` | `text` | `jsonl` writes JSON Lines, for scripts and dashboards |
| `logInventory` | false | Record what players carry when they die or log out |
| `logChat`, `logCommands`, `logBlocks`, `logContainers`, `logItems`, `logGameMode`, `logTeleports` | true | Turn each category on or off |
| `maxLogSizeMb` | 5 | Size at which a log file is archived |
| `useUuidFolders` | false | Name folders by UUID instead of player name |
| `ignoredPlayers`, `ignoredWorlds`, `ignoredCommands` | | Leave these out of the logs |

Every setting is explained inside the file.

### Alerts

Set `enableAlerts = true` to warn online operators when a watched player, command or category shows up. Choose them in `watchedPlayers`, `watchedCommands` and `alertEventTypes`.

For Discord, fill in `discordWebhookUrl` and set `discordWebhookEnabled = true`. Keep that URL private: anyone who has it can post in your channel.

## Reporting a problem

Open an [issue](https://github.com/jonatasperaza/Minecraft-admin-logger/issues) with your Minecraft version, your modpack or mod list and the server's `latest.log`. Remove anything private from the log first.

## Support

AdminLogger is free. If it helps your server, you can support its development:

[![Sponsor on GitHub](https://img.shields.io/badge/Sponsor-GitHub-EA4AAA?style=for-the-badge&logo=githubsponsors&logoColor=white)](https://github.com/sponsors/jonatasperaza)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy_Me_a_Coffee-FFDD00?style=for-the-badge&logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/jonatasperaza)

## Building

Each Minecraft version has its own branch, named after it. Check out the one you want and run `./gradlew build`. The jar ends up in `build/libs`.

## License

[MIT](LICENSE)
