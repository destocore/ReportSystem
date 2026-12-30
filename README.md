# 🛡️ ReportSystem
[![GPLv3](https://img.shields.io/badge/License-GPL-yellow.svg)](https://github.com/destocore/ReportSystem/blob/master/LICENSE)

# 📖 Language
**EN-UK** (Current)

[RU-RU](https://github.com/destocore/ReportSystem/blob/master/lang/ru-ru.md)

---

>[!IMPORTANT]
>**ReportSystem** is a lightweight, asynchronous, cross-server player reporting engine built specifically for **Velocity** proxy infrastructure.
>
>The system is engineered for zero-lag proxy execution. All database read/write operations run asynchronously via `CompletableFuture`, eliminating main-thread I/O blocking during peak network activity while supporting seamless switching between embedded **SQLite** and remote **MySQL** storage backends.

---

## 🚀 Key Features

*   ⚡ **Non-Blocking Async Storage:** Fully asynchronous SQLite and MySQL execution pipelines prevent main proxy thread stalls during database queries.
*   🗂️ **Hierarchical Report Aggregation:** Automatically groups incoming reports by target player, displaying nested infraction histories with timestamps, online indicators, reporter identities, and origin server tags.
*   🖱️ **Interactive Adventure Chat UI:** Rich, zero-dependency clickable chat interface featuring hover tooltips, one-click history inspection, and instant ticket clearance.
*   👁️ **Cross-Server Spectator Bridge:** Dynamic `[Teleport]` button (shown only when the target player is online) for seamless staff server switching and automatic `GameMode.SPECTATOR` teleportation via the optional `ReportSystemTeleporter` backend module.
*   🔔 **Real-Time Staff Alerts & Full Localization:** Instant clickable broadcast notifications dispatched to online moderators with `reportsystem.admin`, plus 100% customizable messages, buttons, and hover texts in `config.yml`.

---

## ⚙️ Configuration Specification

The default configuration layer initializes at: `plugins/reportsystem/config.yml`

### 📊 Core System Modules (`database` & `settings`)

| Section Node | Parameter | Data Type | Description | Default |
| :--- | :--- | :---: | :--- | :---: |
| **database** | `type` | `String` | Storage backend driver:<br>`sqlite` — Local embedded database (`reports.db`)<br>`mysql` — Remote SQL server connection | `"sqlite"` |
| **database.mysql** | `host` | `String` | Target MySQL server IP address or domain hostname. | `"localhost"` |
| | `port` | `int` | Target MySQL server TCP port. | `3306` |
| | `database` | `String` | Target database schema name. | `"reports"` |
| | `username` | `String` | Authentication username for the database connection. | `"root"` |
| | `password` | `String` | Authentication password for the database connection. | `""` |
| **settings** | `teleport-enabled` | `boolean` | Toggles the interactive `[Teleport]` action button and `/reports tp` subcommand (requires `ReportSystemTeleporter` on backend servers). | `true` |
| | `auto-check-update` | `boolean` | Enables automatic asynchronous update checks on proxy startup. | `true` |
| | `date-format` | `String` | `SimpleDateFormat` pattern used to render report timestamps in history logs. | `"dd.MM HH:mm"` |

### 💬 General & Notification Messages (`messages`)

| Parameter | Data Type | Description | Default |
| :--- | :---: | :--- | :--- |
| `prefix` | `String` | Global chat prefix prepended to system responses. | `"&c[Report] &r"` |
| `only-players` | `String` | Error payload returned when a console source attempts to invoke player-only commands. | `"&cOnly players can execute this command!"` |
| `no-permission` | `String` | Access denied message broadcasted when a user lacks `reportsystem.admin`. | `"&cYou do not have permission to do that!"` |
| `db-error` | `String` | Error message shown if a command is executed while the database connection is unavailable. | `"&cError: database is not connected!"` |
| `unknown-server` | `String` | Fallback server name displayed if the sender's current backend server cannot be resolved. | `"Unknown"` |
| `usage-report` | `String` | Syntax hint returned when `/report` is invoked with insufficient arguments. | `"&eUsage: /report <player> <reason>"` |
| `player-offline` | `String` | Notification dispatched when the specified `%player%` is not connected to the proxy. | `"&cPlayer &e%player% &cis currently offline!"` |
| `self-report` | `String` | Restriction payload preventing players from filing reports against themselves. | `"&cYou cannot report yourself!"` |
| `report-sent` | `String` | Confirmation message sent to the reporter (`%target%`, `%reason%`). | `"&aYour report against &e%target% &ahas been submitted! Reason: &f%reason%"` |
| `reports-empty` | `String` | Status message displayed when the active infraction table is empty. | `"&aThere are no active reports!"` |

### 🔔 Staff Alert Payload (`messages.admin-notify`)

| Parameter | Data Type | Placeholders | Description | Default |
| :--- | :---: | :---: | :--- | :--- |
| `text` | `String` | `%sender%`, `%target%`, `%reason%`, `%server%` | Chat alert message broadcasted to online moderators upon a new report. | `"&c[New Report] &e%sender% &7-> &c%target%&7: &f%reason% &7[&b%server%&7]"` |
| `hover` | `String` | `%sender%`, `%target%`, `%reason%`, `%server%` | Hover tooltip displayed when pointing at the new report alert. | `"&eClick to view all reports against &c%target%"` |

### 📋 Reported Players Overview (`messages.reports-list`)

| Parameter | Data Type | Placeholders | Description | Default |
| :--- | :---: | :---: | :--- | :--- |
| `header` | `String` | — | Title header printed at the top of the `/reports` overview list. | `"&6&l=== Reported Players (Click to open) ==="` |
| `status-online` | `String` | — | Indicator badge rendered when the reported player is currently online. | `"&a●"` |
| `status-offline` | `String` | — | Indicator badge rendered when the reported player is offline. | `"&7●"` |
| `entry` | `String` | `%status%`, `%target%`, `%count%` | Line format for each reported player entry in the grouped list. | `" %status% &c&l%target% &7(reports: &e%count%&7) &a[Open]"` |
| `entry-hover` | `String` | `%target%`, `%count%` | Hover tooltip displayed when hovering over a player entry in `/reports`. | `"&eClick to view all reports against &c%target%"` |

### 🗂️ Player Report History & Buttons (`messages.player-history`)

| Parameter | Data Type | Placeholders | Description | Default |
| :--- | :---: | :---: | :--- | :--- |
| `empty` | `String` | `%target%` | Message displayed when `/reports <player>` finds no active reports for the target. | `"&ePlayer &c%target% &ehas no active reports."` |
| `header` | `String` | `%target%` | Title header printed at the top of a specific player's report history. | `"&6&l=== Reports against &c&l%target% &6&l==="` |
| `entry` | `String` | `%time%`, `%server%`, `%sender%`, `%reason%`, `%target%` | Line format for each individual report entry in the target's history. | `" &7[%time%] &8[&b%server%&8] &e%sender%&7: &f%reason%"` |
| `btn-back` | `String` | — | Interactive button text that returns the moderator to the `/reports` list. | `"&e[« Back]"` |
| `btn-back-hover` | `String` | — | Hover tooltip for the `[« Back]` button. | `"&7Return to all players"` |
| `btn-tp` | `String` | `%target%` | Interactive button text for Spectator teleportation (visible only if target is online). | `"  &b[➤ Teleport]"` |
| `btn-tp-hover` | `String` | `%target%` | Hover tooltip for the `[➤ Teleport]` button. | `"&bEnable Spectator and TP to &e%target%"` |
| `btn-clear` | `String` | `%target%` | Interactive button text to close and delete all reports against the target. | `"  &c[✖ Close reports]"` |
| `btn-clear-hover` | `String` | `%target%` | Hover tooltip for the `[✖ Close reports]` button. | `"&cDelete all reports against &e%target%"` |

### 🛠️ Moderation & Teleport Feedback (`messages.admin-actions`)

| Parameter | Data Type | Placeholders | Description | Default |
| :--- | :---: | :---: | :--- | :--- |
| `cleared` | `String` | `%target%` | Confirmation message sent after deleting all reports against a player. | `"&aAll reports against &e%target% &ahave been deleted!"` |
| `tp-only-players` | `String` | — | Error shown when console attempts to invoke `/reports tp <player>`. | `"&cTeleportation is only available for players!"` |
| `tp-offline` | `String` | `%target%` | Error shown when trying to teleport to a player who went offline. | `"&cPlayer &e%target% &cis currently offline!"` |
| `tp-no-server` | `String` | — | Error shown if Velocity cannot resolve the target player's backend server. | `"&cCould not determine the player's server!"` |
| `tp-connecting` | `String` | `%server%` | Status message sent while transferring the moderator to the target's server. | `"&eConnecting to server &b%server%&e..."` |
| `tp-failed` | `String` | — | Error shown if the proxy connection transfer to the target server fails. | `"&cFailed to connect to the player's server!"` |

---

## 📋 Commands & Permissions

| Command | Arguments | Description | Permission Node |
| :--- | :--- | :--- | :--- |
| `/report` | `<player> <reason>` | Submit a cross-server report against an online player. | *None (Default)* |
| `/reports` | — | Display the grouped list of reported players. | `reportsystem.admin` |
| `/reports` | `<player>` | Inspect detailed report history for a specific target. | `reportsystem.admin` |
| `/reports` | `tp <player>` | Switch to the target's server and enter Spectator mode. | `reportsystem.admin` |
| `/reports` | `clear <player>` | Purge all active reports associated with the target. | `reportsystem.admin` |
| `/reports` | `reload` | Hot-reload `config.yml` from disk without proxy restart. | `reportsystem.admin` |

## ⚡ Quick Start & Deployment

### 1. Proxy Installation (Velocity)
1. Download `ReportSystem.jar` from the [Releases](https://github.com/destocore/ReportSystem/blob/velocity-3.3.0) tab.
2. Place the JAR archive into your Velocity `plugins/` directory.
3. Restart the proxy to generate `plugins/reportsystem/config.yml` and initialize the database schema.

### 2. Backend Bridge Installation (Optional — Paper / Spigot)
*Required only if `settings.teleport-enabled` is set to `true`.*
1. Download `ReportSystemTeleporter.jar` from [Releases](https://github.com/destocore/ReportSystemTeleporter/blob/spigot-1.20).
2. Drop the archive into the `plugins/` folder of all backend game servers (Lobby, Survival, etc.).
3. Assign the `reportsystem.admin` permission node to staff across both Velocity and backend servers.

---

## 📱 Supported Versions
# Velocity
[![velocity-3.3.0+ (BETA)](https://img.shields.io/badge/velocity%203.3.0+-BETA-yellow.svg)](https://github.com/destocore/ReportSystem/blob/velocity-3.3.0)