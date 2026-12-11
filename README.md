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
*   🗂️ **Hierarchical Report Aggregation:** Automatically groups incoming reports by target player, displaying nested infraction histories with timestamps, reporter identities, and origin server tags.
*   🖱️ **Interactive Adventure Chat UI:** Rich, zero-dependency clickable chat interface featuring hover tooltips, one-click history inspection, and instant ticket clearance.
*   👁️ **Cross-Server Spectator Bridge:** Seamless staff server switching and automatic `GameMode.SPECTATOR` teleportation to reported players via the optional `ReportSystemTeleporter` backend module.
*   🔔 **Real-Time Staff Alerts:** Instant clickable broadcast notifications dispatched to online moderators with the `reportsystem.admin` permission node.

---

## ⚙️ Configuration Specification

The default configuration layer initializes at: `plugins/reportsystem/config.yml`

### 📊 Core System Modules

| Section Node | Parameter | Data Type | Description | Default |
| :--- | :--- | :---: | :--- | :---: |
| **database** | `type` | `String` | Storage backend driver:<br>`sqlite` — Local embedded database (`reports.db`)<br>`mysql` — Remote SQL server connection | `"sqlite"` |
| **database.mysql** | `host` | `String` | Target MySQL server IP address or domain hostname. | `"localhost"` |
| | `port` | `int` | Target MySQL server TCP port. | `3306` |
| | `database` | `String` | Target database schema name. | `"reports"` |
| | `username` | `String` | Authentication username for the database connection. | `"root"` |
| | `password` | `String` | Authentication password for the database connection. | `""` |
| **settings** | `teleport-enabled` | `boolean` | Toggles the interactive `[Teleport]` action button and `/reports tp` subcommand (requires `ReportSystemTeleporter` on backend servers). | `true` |

### 💬 Custom Notification Payloads (`messages`)

| Parameter | Type | Functional Scope Description |
| :--- | :---: | :--- |
| `prefix` | `String` | Global chat prefix prepended to system responses. |
| `only-players` | `String` | Error payload returned when a console source attempts to invoke player-only commands. |
| `no-permission` | `String` | Access denied message broadcasted when a user lacks `reportsystem.admin`. |
| `usage-report` | `String` | Syntax hint returned when `/report` is invoked with insufficient arguments. |
| `player-offline` | `String` | Notification dispatched when the specified `%player%` is not connected to the proxy. |
| `self-report` | `String` | Restriction payload preventing players from filing reports against themselves. |
| `report-sent` | `String` | Confirmation message sent to the reporter (`%target%`, `%reason%`). |
| `admin-notify` | `String` | Real-time clickable alert dispatched to online staff (`%sender%`, `%target%`, `%reason%`, `%server%`). |
| `reports-empty` | `String` | Status message displayed when the active infraction table is empty. |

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

---

## ⚡ Quick Start & Deployment

### 1. Proxy Installation (Velocity)
1. Download `ReportSystem.jar` from the [Releases](https://github.com/destocore/ReportSystem/blob/velocity-3.3.0) tab.
2. Place the JAR archive into your Velocity `plugins/` directory.
3. Restart the proxy to generate `plugins/reportsystem/config.yml` and initialize the database schema.

### 2. Backend Bridge Installation (Optional — Paper / Spigot)
*Required only if `settings.teleport-enabled` is set to `true`.*
1. Download `ReportSystemTeleporter.jar` from [Releases](https://github.com/destocore/ReportSystem/blob/spigot-1.20).
2. Drop the archive into the `plugins/` folder of all backend game servers (Lobby, Survival, etc.).
3. Assign the `reportsystem.admin` permission node to staff across both Velocity and backend servers.

---

## 📱 Supported Versions
# Velocity
[![velocity-3.3.0+ (BETA)](https://img.shields.io/badge/velocity%203.3.0+-BETA-yellow.svg)](https://github.com/destocore/ReportSystem/blob/velocity-3.3.0)
# Spigot
[![Spigot 1.20-1.21.11 (Teleporter) (BETA)](https://img.shields.io/badge/spigoty%20[1.20%20%E2%80%93%201.20.11]-BETA-yellow.svg)](https://github.com/destocore/ReportSystem/blob/spigot-1.20)