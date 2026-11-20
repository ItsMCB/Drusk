# ✨ Drusk

![License](https://img.shields.io/github/license/ItsMCB/Drusk?color=7c3aed)
![Version](https://img.shields.io/github/v/release/ItsMCB/Drusk?color=7c3aed&label=version)
![Paper](https://img.shields.io/badge/Paper-26.3-7c3aed?logo=papermc)
[![Discord](https://img.shields.io/badge/Discord-Libre_Galaxy-7c3aed?logo=discord&logoColor=f5f5f5)](https://discord.gg/86qJJHtDgT)

Modular core feature suite for Paper 26.3 servers featuring an interactive character & skin system, firework designer, creative builder utilities, WorldEdit helpers, teleportation & spawn management, server diagnostics, and Discord event logging.

---

## 📑 Table of Contents

- [Requirements & Installation](#-requirements--installation)
- [Quick Start](#-quick-start)
- [Commands](#-commands)
  - [Core (`/drusk`)](#core-drusk)
  - [Characters, Nicknames & Skins (`/char`, `/nick`, `/skin`)](#characters-nicknames--skins-char-nick-skin)
  - [Teleportation & Spawn (`/spawn`, `/back`, `/top`, `/tpm`, `/tpto`, `/tphere`)](#teleportation--spawn-spawn-back-top-tpm-tpto-tphere)
  - [Creative, Building & WorldEdit (`/fw`, `/specialitems`, `/item`, `/wm`, `/colors`, etc.)](#creative-building--worldedit-fw-specialitems-item-wm-colors-etc)
  - [Administration & Diagnostics (`/status`, `/gamemode`, `/flyspeed`, `/inventory`, `/smite`)](#administration--diagnostics-status-gamemode-flyspeed-inventory-smite)
  - [Messaging, Books & Proxy (`/msg`, `/say`, `/opentext`, `/connect`)](#messaging-books--proxy-msg-say-opentext-connect)
- [Interactive Features & Server Events](#-interactive-features--server-events)
  - [Character & Skin Persistence](#character--skin-persistence)
  - [Firework Designer](#firework-designer)
  - [Special Builder Items](#special-builder-items)
  - [Armor Stand Editor](#armor-stand-editor)
  - [Tab List & Join/Leave/Death Events](#tab-list--joinleavedeath-events)
  - [Virtual Text Books](#virtual-text-books)
  - [Discord Event Logger](#discord-event-logger)
- [Configuration](#-configuration)
- [Placeholders & Developer API](#-placeholders--developer-api)
- [Help & License](#-help--license)

---

## 🚀 Requirements & Installation

### Requirements
- **Paper 26.3**
- **Java 25+**
- **[VexelCore](https://github.com/ItsMCB/VexelCore)** *(required plugin dependency)*

### Optional Plugin Integrations
- **[Voyage](https://github.com/ItsMCB/Voyage)**: Automatically loads offline managed dimensions when players use `/spawn` or `/back`, and provides a fallback world for client biome refreshes in `/wm`.
- **[PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI)**: Registers Drusk's `%drusk_*%` expansion and parses placeholders in the Tab list, join/leave/death messages, and `/opentext` books.
- **[FancyNpcs](https://github.com/FancyMcPlugins/FancyNpcs)**: Powers `/create-centered-npc` for spawning block-centered, direction-aligned NPCs.
- **[CoreProtect](https://github.com/PlayPro/CoreProtect)**: Displays recent block placements, breaks, and interactions in `/status player <player> --full`.
- **[Citizens](https://github.com/CitizensDev/Citizens2)**: Supported for NPC skin copying and target interactions.

### Installation
1. Install **VexelCore** into your server's `plugins/` directory.
2. Download `Drusk.jar` and place it into `plugins/`.
3. Start the server. Drusk automatically initializes `plugins/Drusk/` with:
   - `config.yml`: Main feature toggles, character/firework limits, and server event settings
   - `costumes.yml`: Built-in skin packs
   - `drusk.db`: Embedded SQLite database (WAL mode) storing saved personal/community characters, nicknames, active skins, and custom fireworks
   - `texts/`: Directory for YAML virtual book files (opened via `/opentext`)
   - `skins/`: Output directory for `.png` textures exported via `/skin export`

---

## ⚡ Quick Start

```bash
# Set the server spawn and first-join spawn centered on your current block
/spawn set regular --center
/spawn set firstjoin --center

# Open the interactive Character Editor dialog (manage nickname, skin, and character presets)
/char

# Copy the skin of the player or NPC you're looking at
/skin copy target

# Open the interactive Firework Designer dialog
/fw

# Open the Special Items menu (invisible frames, light blocks, portal blocks, etc.)
/specialitems

# Center yourself on your current block facing north
/tpm north

# Inspect full player diagnostics (profile cache, client options, and CoreProtect logs)
/status player Notch --full
```

---

## 📖 Commands

### Core (`/drusk`)

| Command | Description | Permission |
| :--- | :--- | :--- |
| `/drusk reload` | Reloads `config.yml`, `costumes.yml`, SQLite caches, `texts/`, features, and online display names. | `drusk.admin` |

---

### Characters, Nicknames & Skins (`/char`, `/nick`, `/skin`)

| Command | Description | Permission |
| :--- | :--- | :--- |
| `/char` | Opens the interactive Character Editor dialog. | `drusk.character` |
| `/char save <name> [description]` | Saves your current skin and nickname as a private character preset. | `drusk.character` |
| `/char apply <name>` | Equips one of your saved characters or a published community character. | `drusk.character` |
| `/char reset` | Resets your nickname and skin customization back to your default Mojang profile. | `drusk.character` |
| `/nick [nickname\|reset]` | Opens the Nickname Editor dialog, sets a new nickname (`1–25` visible characters), or resets it. | `drusk.character` |
| `/nick for <player> <nickname\|reset>` | Changes or resets another online player's nickname. | `drusk.character.others` |
| `/skin` *(or `/skin select`)* | Opens the Skin Packs dialog to browse built-in packs and saved/community character skins. | `drusk.skin` |
| `/skin copy target` | Copies the skin of the player or NPC in your crosshair (up to 7 blocks). | `drusk.skin` |
| `/skin copy online [player]` | Copies an online player's skin (or opens a player selector dialog if omitted). | `drusk.skin` |
| `/skin copy username <username\|uuid>` | Fetches and applies a skin by Minecraft username or UUID. | `drusk.skin` |
| `/skin copy hand` | Copies the skin texture and signature from a `PLAYER_HEAD` held in your main hand. | `drusk.skin` |
| `/skin cached` | Opens a paginated dialog of all player skins cached by VexelCore. | `drusk.skin` |
| `/skin export <name>` | Exports your current skin texture as `<name>.png` to `plugins/Drusk/skins/`. | `drusk.skin.export` |
| `/skin reset` | Restores your default Mojang skin. | `drusk.skin` |

#### Additional Character Permissions
- `drusk.character.color` *(or `drusk.admin`)*: Allows using `&` color/formatting codes in nicknames and character names.
- `drusk.character.skin` *(or `drusk.skin` / `drusk.admin`)*: Applies character preset skins when equipping presets (while `drusk.skin` unlocks `/skin` and the Skin Editor inside `/char`).

---

### Teleportation & Spawn (`/spawn`, `/back`, `/top`, `/tpm`, `/tpto`, `/tphere`)

| Command | Description | Permission |
| :--- | :--- | :--- |
| `/spawn` | Teleports you to the server spawn area *(requires `spawn.enabled: true`)*. | *(None)* |
| `/spawn set [firstjoin\|regular] [--center]` | Sets the regular or first-join spawn location. Pass `--center` to snap X/Z to `.5`. | `drusk.spawn.set` |
| `/spawn preview [firstjoin\|regular]` | Teleports you to preview the regular or first-join spawn point. | `drusk.spawn.set` |
| `/back` | Teleports you back to your previous location before your last teleport. | `drusk.back` |
| `/top [player]` | Teleports yourself (or `[player]` with `drusk.top.others`) to the highest safe solid block. | `drusk.top` / `drusk.top.others` |
| `/tpm [direction]` | Teleports to the center of your current block with optional compass (`north`, `se`), relative (`left`, `right`, `back`, `forward`), or numeric yaw alignment. | `drusk.tp.m` |
| `/tpto <player> [reason]` | Sends a clickable 5-minute teleport request to `<player>` *(or teleports immediately if sender has `drusk.admin`)*. | `drusk.tpto` |
| `/tpto accept <player>` | Accepts a pending teleport request from `<player>`. | `drusk.tpto` |
| `/tphere <player>` | Teleports an online player directly to your location. | `drusk.tphere` |

> [!NOTE]
> If **Voyage** is installed and the destination world for `/spawn` or `/back` is currently unloaded, Drusk automatically loads the dimension before teleporting the player.

---

### Creative, Building & WorldEdit (`/fw`, `/specialitems`, `/item`, `/wm`, `/colors`, etc.)

| Command | Description | Permission |
| :--- | :--- | :--- |
| `/fw` | Opens the interactive Firework Designer dialog to create, edit, save, and share rockets. | `drusk.firework` |
| `/specialitems` | Opens the Special Items GUI for obtaining unobtainable and custom-state builder blocks/items. | `drusk.specialitems` |
| `/whattobuild` | Generates three random build prompts combining styles and structures/vehicles. | `drusk.whattobuild` |
| `/item info` | Inspects the item in your main hand (type, name, lore, custom model data, PDC keys, flags, attributes). | `drusk.item.edit` |
| `/item rename <name>` | Sets the display name of your held item (supports `&` formatting codes). | `drusk.item.edit` |
| `/item modeldata <value>` | Sets the integer custom model data float component on your held item. | `drusk.item.edit` |
| `/item lore set <line> <text>` | Sets or appends a 1-indexed lore line on your held item (supports `&` formatting codes). | `drusk.item.edit` |
| `/item lore remove <line>` | Removes a 1-indexed lore line from your held item. | `drusk.item.edit` |
| `/item lore reset` | Clears all lore from your held item. | `drusk.item.edit` |
| `/wm` | Opens the WorldEdit Helper Menu dialog (Biome Selector, Grass & Ferns brush, Liquid Fill/Drain). | `drusk.wm` |
| `/w`, `/1`, `/2` | Quick shortcuts that execute WorldEdit's `//wand`, `//pos1`, and `//pos2`. | *(Delegates to WorldEdit)* |
| `/create-centered-npc <id> [direction]` | Creates a FancyNpcs NPC centered on your block with compass, relative, or numeric yaw alignment. | `drusk.admin` |
| `/colors [text]` | Displays legacy `&` color/formatting codes, or formats and splits `[text]`. | `drusk.colors` |
| `/colors view` | Displays the color and formatting code reference chart. | `drusk.colors` |
| `/colors gettranslation <key>` | Renders a globally registered Minecraft translation component by key. | `drusk.colors` |

---

### Administration & Diagnostics (`/status`, `/gamemode`, `/flyspeed`, `/inventory`, `/smite`)

| Command | Description | Permission |
| :--- | :--- | :--- |
| `/status player <player> [--full]` | Displays offline/online player stats. Pass `--full` for VexelCore skin cache, client options, and CoreProtect logs. | `drusk.admin` |
| `/status playerdata delete <world>` | Kicks all online players, deletes playerdata for the specified loaded world, and shuts down the server. | `drusk.admin` |
| `/status server` | Displays IP, port, player slots, Nether/End state, version, view distance, whitelist, and vendor links. | `drusk.admin` |
| `/status jvm` | Displays JVM uptime, memory usage, OS/architecture, JVM version, CPU cores, threads, and startup flags. | `drusk.admin` |
| `/status storage` | Displays disk usage for the server root folder, `plugins/` directory, and system disk space. | `drusk.admin` |
| `/gamemode <mode> [player]` | Sets game mode (`creative`, `survival`, `adventure`, `spectator`) for yourself or `[player]`. | `drusk.gamemode` + mode perms |
| `/gmc`, `/gms`, `/gma`, `/gmsp [player]` | Game mode shortcuts for Creative, Survival, Adventure, and Spectator. | `drusk.gamemode.self.<mode>` / `drusk.gamemode.other.<mode>` |
| `/flyspeed <0.0-10.0\|reset> [player]` | Sets flight speed (or resets to `1.0`) for yourself or `[player]`. *(Alias: `/fs`)* | `drusk.flyspeed` |
| `/inventory open <username>` | Opens another online player's live inventory for inspection/editing. | `drusk.admin` |
| `/inventory clear <username>` | Clears another online player's inventory. | `drusk.admin` |
| `/smite <player> [amount]` | Strikes lightning effects on an online player `1–100` times. | `drusk.smite` |

---

### Messaging, Books & Proxy (`/msg`, `/say`, `/opentext`, `/connect`)

| Command | Description | Permission |
| :--- | :--- | :--- |
| `/msg <player> <message>` | Sends a private message with click-to-reply and sound notification *(requires `messaging.enabled: true`)*. | `drusk.msg` |
| `/say <message>` | Sends a chat message as yourself via command *(requires `messaging.enabled: true`)*. | *(None)* |
| `/opentext <file>` | Opens `plugins/Drusk/texts/<file>.yml` as a virtual written book. | `drusk.book.open` |
| `/connect <serverName>` | Requests a proxy transfer to `<serverName>` via VexelCore plugin messaging. | *(None)* |

> [!TIP]
> Online staff with the `drusk.mod` permission automatically receive social-spy copies of `/msg` private messages for moderation.

---

## 🛠️ Interactive Features & Server Events

### Character & Skin Persistence
- **Unified Character Presets (`/char`):** Players can combine a custom nickname and skin into a named character preset, keep it private under **Your Characters**, or publish it to **Community Characters** (searchable by name, description, or creator). Presets can be equipped in full (nickname + skin) or skin-only (from `/char` or `/skin`).
- **Built-in Costume Packs:** `costumes.yml` ships with curated skin categories including *Random*, *Materials*, *Special*, *Legacy Console Default*, *Summer of Arcade*, *Skin Pack One*, *Skin Pack Two*, and *Our Gift to You*.
- **Relog Persistence:** When `character.persist-skin-on-relog` is enabled in `config.yml`, Drusk automatically restores a permitted player's active custom skin upon joining.
- **Impersonation Protection:** Players without `drusk.admin` are prevented from setting a nickname or saving a character that matches another online or cached player's username.

### Firework Designer
Accessible via `/fw`, the Firework Designer provides a dialog-driven rocket studio:
- **Create or Modify:** Build a new rocket stack from scratch or load the `FIREWORK_ROCKET` currently in your main hand.
- **Flight Power & Effects:** Configure flight power (`0–10`) and up to 11 explosion effects per rocket (shape, flicker, trail, initial colors, and fade colors using preset dyes or custom `#RRGGBB` hex codes).
- **Personal & Public Saves:** Save personal firework presets in `drusk.db` (configurable limit via `firework.max-saved-per-player`, default `30`) and toggle them between **Private** and **Public** so other players on the server can browse and obtain copies.

### Special Builder Items
Running `/specialitems` opens a menu containing specialized building blocks and tools:
- **Utility Blocks:** Barrier, Structure Void, Debug Stick, Knowledge Book
- **Invisible Frames:** Invisible Item Frame & Invisible Glow Item Frame
- **Block States:** Lit Furnace, Lit Blast Furnace, Lit Smoker, Unlit Campfire, Snowy Grass
- **Interactive Light Block:** Right-click air while holding a Light block to open a level selector (`1–15`).
- **Interactive Open Trapdoor:** Places in an open state; right-click air to switch between any trapdoor wood/metal material.
- **Portal Blocks:** End Portal, End Gateway, Nether Portal (X-axis), Nether Portal (Z-axis)
- **Extras:** Infinite Night Vision Potion & Arctic Fox Spawn Egg

### Armor Stand Editor
- **Activation:** Hold **Sneak (Shift) + Left-Click** an Armor Stand with the `drusk.editor.armorstand` permission.
- **Property Toggles:** Base Plate, Small/Normal Size, Arms, Visibility, Gravity, Glowing, and Custom Name Visibility.
- **Pose Controls:** Adjust X, Y, and Z Euler angles (`±0.25` radians per click) individually for Head, Body, Left/Right Arm, and Left/Right Leg, or reset individual/full-body poses.

### Tab List & Join/Leave/Death Events
- **Tab List (`tab`):** Periodically updates player list header, footer, and tab display name with PlaceholderAPI support.
- **Join & First-Join (`events.join`):**
  - Custom join and first-join chat announcements with interactive click-to-run welcome commands (`/say Welcome, <player>` / `/say wb <player>`).
  - Configurable join Title & Subtitle with fade-in, stay, and fade-out durations, plus a note-block chime.
  - Optional automatic teleportation to first-join or regular spawn (`spawn-teleport.on-first-join` / `on-join`).
- **Leave & Death (`events.leave`, `events.death`):** Custom quit and death messages with PlaceholderAPI support.
- **Chat & Join Sound Notifications:** Players with `drusk.msg.notify` hear a subtle sound effect whenever another player joins the server or sends a chat message.

### Virtual Text Books
Place `.yml` files inside `plugins/Drusk/texts/` (e.g., `plugins/Drusk/texts/welcome.yml`) to make them readable in-game via `/opentext <file>`:

```yaml
# PLEASE DO NOT EDIT THE FILE VERSION
file-version: 1

sections:
  - - message-text: Hello and welcome, %player_name%!
      ==: me.itsmcb.vexelcore.bukkit.api.text.BukkitMsgBuilder
```

### Discord Event Logger
When `logging.enabled: true` is configured with a valid bot `token` and `channel-id` in `config.yml`, Drusk initializes JDA at startup and posts rich embeds (with player avatar icons) to Discord for:
- Player joins (`[+] <player>`)
- Player quits (`[-] <player>`)
- Player chat messages
- Executed player commands

---

## ⚙️ Configuration

### `config.yml`

```yaml
file-version: 4

tab:
  enabled: false
  name: "%luckperms_prefix%&f%drusk_nickname_or_playername_context%"
  top:
    - '                                        '
    - "&d&lLibre Galaxy"
    - "&7play.libregalaxy.org"
    - ''
  bottom:
    - ''
    - "&7Server: &d%server_name% &8| &7Ping: &d%player_ping%ms"
    - "&7Online: &d%server_online% &8| &7Global: &d%bungee_total%"
    - ''

spawn:
  enabled: false
  first-join-location: null
  location: null

character:
  apply-display-name: true
  persist-skin-on-relog: true
  max-saved-per-player: 30

firework:
  max-saved-per-player: 30

messaging:
  enabled: false

events:
  join:
    enabled: false
    # Leave empty to disable default message
    message: "&e%player_name% jumped into the server"
    first-join-message: "&e%player_name% joined for the first time!"
    title:
      title-message: "&dʟɪʙʀᴇ ɢᴀʟᴀxʏ"
      subtitle-message: "&3ᴡᴇʟᴄᴏᴍᴇ"
      fade-in: 1
      stay: 5
      fade-out: 1
    spawn-teleport:
      on-first-join: true
      on-join: true
  leave:
    enabled: false
    # Leave empty to disable default message
    message: "&e%player_name% had to leave"
  death:
    enabled: false
    # Leave empty to disable default message
    message: "&e%player_name% got rekt"

logging:
  enabled: false
  token: ""
  channel-id: ""
```

---

## 📡 Placeholders & Developer API

### PlaceholderAPI Expansion
When **PlaceholderAPI** is installed, Drusk automatically registers the `drusk` expansion:

| Placeholder | Output When Nicknamed | Output Without Nickname |
| :--- | :--- | :--- |
| `%drusk_nickname_or_playername%` | `~<nickname>&r` | `<player_name>` |
| `%drusk_nickname_or_playername_context%` | `~<nickname>&r (<player_name>)` | `<player_name>` |

### Developer API & Events

```java
// Generate random build prompts
String style = DruskAPI.randomBuildStyle(); // e.g., "Solarpunk", "Gothic", "Art Deco"
String thing = DruskAPI.randomBuildThing(); // e.g., "Fortress", "Spaceship", "Marketplace"
```

| Event | Cancellable | Description |
| :--- | :---: | :--- |
| `ArmorStandEditStartEvent` | ✅ | Fired when a player shift-left-clicks an armor stand with `drusk.editor.armorstand`. Cancel to prevent opening the editor GUI. |

---

## ✋ Help & License

- **Support & Community:** Join the [Libre Galaxy Discord](https://discord.gg/86qJJHtDgT).
- **License:** Licensed under the [GNU General Public License v3.0](LICENSE).
