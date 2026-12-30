# 🛡️ ReportSystem
[![GPLv3](https://img.shields.io/badge/License-GPL-yellow.svg)](https://github.com/destocore/ReportSystem/blob/master/LICENSE)

# 📖 Язык
**RU-RU** (Текущий)

[EN-UK](https://github.com/destocore/ReportSystem/blob/master/README.md)

---

>[!IMPORTANT]
>**ReportSystem** — это лёгкий, асинхронный кросс-серверный движок системы жалоб, разработанный специально для прокси-инфраструктуры **Velocity**.
>
>Система спроектирована для работы без нагрузки на основной поток прокси. Все операции чтения и записи в базу данных выполняются асинхронно через `CompletableFuture`, полностью исключая блокировки ввода-вывода (I/O) при высоком онлайне, и поддерживают мгновенное переключение между локальной **SQLite** и удалённой **MySQL**.

---

## 🚀 Ключевые возможности

*   ⚡ **Асинхронная работа с БД:** неблокирующие запросы к SQLite и MySQL исключают зависания основного потока прокси-сервера.
*   🗂️ **Иерархическая группировка жалоб:** автоматическая сортировка по никам нарушителей с индикаторами онлайна, вложенной историей причин, отправителей, времени и сервера, откуда пришла жалоба.
*   🖱️ **Интерактивный интерфейс в чате:** кликабельное меню на базе Adventure без сторонних зависимостей с всплывающими подсказками и управлением жалобами в один клик.
*   👁️ **Кросс-серверная телепортация в Spectator:** динамическая кнопка `[Телепортироваться]` (появляется только если нарушитель в сети) для автоматического перехода модератора на нужный сервер с включением режима наблюдателя через опциональный модуль `ReportSystemTeleporter`.
*   🔔 **Мгновенные алерты и полная локализация:** кликабельные уведомления о новых жалобах для модераторов с правом `reportsystem.admin`, а также 100% настройка всех текстов, кнопок и ховер-подсказок в `config.yml`.

---

## ⚙️ Спецификация конфигурации

Файл конфигурации по умолчанию создаётся по пути: `plugins/reportsystem/config.yml`

### 📊 Основные модули системы (`database` и `settings`)

| Секция | Параметр | Тип данных | Описание | По умолчанию |
| :--- | :--- | :---: | :--- | :---: |
| **database** | `type` | `String` | Драйвер хранилища данных:<br>`sqlite` — локальная встроенная БД (`reports.db`)<br>`mysql` — подключение к удалённому SQL-серверу | `"sqlite"` |
| **database.mysql** | `host` | `String` | IP-адрес или доменное имя сервера MySQL. | `"localhost"` |
| | `port` | `int` | TCP-порт сервера MySQL. | `3306` |
| | `database` | `String` | Название базы данных (схемы). | `"reports"` |
| | `username` | `String` | Имя пользователя для подключения к БД. | `"root"` |
| | `password` | `String` | Пароль пользователя для подключения к БД. | `""` |
| **settings** | `teleport-enabled` | `boolean` | Включает кнопку `[Телепортироваться]` и подкоманду `/reports tp` (требует установки `ReportSystemTeleporter` на игровых серверах). | `true` |
| | `auto-check-update` | `boolean` | Включает автоматическую фоновую проверку обновлений при запуске прокси. | `true` |
| | `date-format` | `String` | Шаблон `SimpleDateFormat` для отображения даты и времени в истории жалоб. | `"dd.MM HH:mm"` |

### 💬 Общие сообщения и уведомления (`messages`)

| Параметр | Тип данных | Описание | По умолчанию |
| :--- | :---: | :--- | :--- |
| `prefix` | `String` | Глобальный префикс перед системными сообщениями плагина. | `"&c[Report] &r"` |
| `only-players` | `String` | Сообщение об ошибке при попытке вызвать команду игрока из консоли. | `"&cOnly players can execute this command!"` |
| `no-permission` | `String` | Сообщение об отказе в доступе при отсутствии права `reportsystem.admin`. | `"&cYou do not have permission to do that!"` |
| `db-error` | `String` | Ошибка при попытке выполнить команду без активного подключения к БД. | `"&cError: database is not connected!"` |
| `unknown-server` | `String` | Заглушка названия сервера, если не удалось определить текущий бэкенд отправителя. | `"Unknown"` |
| `usage-report` | `String` | Подсказка по синтаксису при вводе `/report` без аргументов. | `"&eUsage: /report <player> <reason>"` |
| `player-offline` | `String` | Уведомление, если указанный игрок `%player%` не в сети. | `"&cPlayer &e%player% &cis currently offline!"` |
| `self-report` | `String` | Запрет на отправку жалобы на самого себя. | `"&cYou cannot report yourself!"` |
| `report-sent` | `String` | Подтверждение успешной отправки жалобы (`%target%`, `%reason%`). | `"&aYour report against &e%target% &ahas been submitted! Reason: &f%reason%"` |
| `reports-empty` | `String` | Сообщение, выводимое при отсутствии активных жалоб в базе. | `"&aThere are no active reports!"` |

### 🔔 Уведомление модераторам (`messages.admin-notify`)

| Параметр | Тип данных | Плейсхолдеры | Описание | По умолчанию |
| :--- | :---: | :---: | :--- | :--- |
| `text` | `String` | `%sender%`, `%target%`, `%reason%`, `%server%` | Текст уведомления в чате для онлайн-модераторов при новой жалобе. | `"&c[New Report] &e%sender% &7-> &c%target%&7: &f%reason% &7[&b%server%&7]"` |
| `hover` | `String` | `%sender%`, `%target%`, `%reason%`, `%server%` | Всплывающая подсказка при наведении курсора на уведомление о жалобе. | `"&eClick to view all reports against &c%target%"` |

### 📋 Список нарушителей (`messages.reports-list`)

| Параметр | Тип данных | Плейсхолдеры | Описание | По умолчанию |
| :--- | :---: | :---: | :--- | :--- |
| `header` | `String` | — | Заголовок в верхней части общего списка `/reports`. | `"&6&l=== Reported Players (Click to open) ==="` |
| `status-online` | `String` | — | Индикатор статуса, когда нарушитель находится в сети. | `"&a●"` |
| `status-offline` | `String` | — | Индикатор статуса, когда нарушитель не в сети. | `"&7●"` |
| `entry` | `String` | `%status%`, `%target%`, `%count%` | Формат строки для каждого нарушителя в сгруппированном списке. | `" %status% &c&l%target% &7(reports: &e%count%&7) &a[Open]"` |
| `entry-hover` | `String` | `%target%`, `%count%` | Всплывающая подсказка при наведении на строку игрока в `/reports`. | `"&eClick to view all reports against &c%target%"` |

### 🗂️ История жалоб игрока и кнопки (`messages.player-history`)

| Параметр | Тип данных | Плейсхолдеры | Описание | По умолчанию |
| :--- | :---: | :---: | :--- | :--- |
| `empty` | `String` | `%target%` | Сообщение, если при вводе `/reports <игрок>` активных жалоб не найдено. | `"&ePlayer &c%target% &ehas no active reports."` |
| `header` | `String` | `%target%` | Заголовок карточки конкретного нарушителя. | `"&6&l=== Reports against &c&l%target% &6&l==="` |
| `entry` | `String` | `%time%`, `%server%`, `%sender%`, `%reason%`, `%target%` | Формат каждой отдельной записи жалобы в истории игрока. | `" &7[%time%] &8[&b%server%&8] &e%sender%&7: &f%reason%"` |
| `btn-back` | `String` | — | Текст кликабельной кнопки возврата к общему списку `/reports`. | `"&e[« Back]"` |
| `btn-back-hover` | `String` | — | Всплывающая подсказка для кнопки возврата назад. | `"&7Return to all players"` |
| `btn-tp` | `String` | `%target%` | Текст кнопки телепортации в Spectator (появляется только если игрок онлайн). | `"  &b[➤ Teleport]"` |
| `btn-tp-hover` | `String` | `%target%` | Всплывающая подсказка для кнопки телепортации. | `"&bEnable Spectator and TP to &e%target%"` |
| `btn-clear` | `String` | `%target%` | Текст кнопки закрытия и удаления всех жалоб на нарушителя. | `"  &c[✖ Close reports]"` |
| `btn-clear-hover` | `String` | `%target%` | Всплывающая подсказка для кнопки закрытия жалоб. | `"&cDelete all reports against &e%target%"` |

### 🛠️ Действия модератора и телепортация (`messages.admin-actions`)

| Параметр | Тип данных | Плейсхолдеры | Описание | По умолчанию |
| :--- | :---: | :---: | :--- | :--- |
| `cleared` | `String` | `%target%` | Подтверждение после успешного удаления всех жалоб на игрока. | `"&aAll reports against &e%target% &ahave been deleted!"` |
| `tp-only-players` | `String` | — | Ошибка при попытке вызвать `/reports tp <игрок>` из консоли. | `"&cTeleportation is only available for players!"` |
| `tp-offline` | `String` | `%target%` | Ошибка при попытке телепортироваться к игроку, который вышел с сервера. | `"&cPlayer &e%target% &cis currently offline!"` |
| `tp-no-server` | `String` | — | Ошибка, если Velocity не смог определить игровой сервер нарушителя. | `"&cCould not determine the player's server!"` |
| `tp-connecting` | `String` | `%server%` | Уведомление при переключении модератора на сервер нарушителя. | `"&eConnecting to server &b%server%&e..."` |
| `tp-failed` | `String` | — | Ошибка при неудачном подключении к бэкенд-серверу нарушителя. | `"&cFailed to connect to the player's server!"` |

---

## 📋 Команды и права

| Команда | Аргументы | Описание | Право |
| :--- | :--- | :--- | :--- |
| `/report` | `<игрок> <причина>` | Отправить кросс-серверную жалобу на онлайн-игрока. | *Не требуется* |
| `/reports` | — | Открыть сгруппированный список нарушителей. | `reportsystem.admin` |
| `/reports` | `<игрок>` | Посмотреть полную историю жалоб на конкретного игрока. | `reportsystem.admin` |
| `/reports` | `tp <игрок>` | Перейти на сервер игрока и включить режим наблюдателя. | `reportsystem.admin` |
| `/reports` | `clear <игрок>` | Закрыть и удалить все жалобы на указанного игрока. | `reportsystem.admin` |
| `/reports` | `reload` | Перезагрузить `config.yml` без перезапуска прокси. | `reportsystem.admin` |

---

## ⚡ Быстрый старт и установка

### 1. Установка на прокси (Velocity)
1. Скачайте `ReportSystem.jar` во вкладке [Releases](https://github.com/destocore/ReportSystem/blob/velocity-3.3.0).
2. Поместите JAR-файл в папку `plugins/` вашего сервера Velocity.
3. Перезапустите прокси для генерации `plugins/reportsystem/config.yml` и инициализации базы данных.

### 2. Установка моста на игровые серверы (Опционально — Paper / Spigot)
*Требуется только если в конфиге включено `settings.teleport-enabled: true`.*
1. Скачайте `ReportSystemTeleporter.jar` из раздела [Releases](https://github.com/destocore/ReportSystemTeleporter/blob/spigot-1.20).
2. Поместите файл в папку `plugins/` всех бэкенд-серверов (Lobby, Survival и т.д.).
3. Выдайте право `reportsystem.admin` модераторам на Velocity и игровых серверах.

---

## 📱 Поддерживаемые версии
# Velocity
[![velocity-4.3.1 (BETA)](https://img.shields.io/badge/velocity%204.3.1-BETA-yellow.svg)](https://github.com/destocore/ReportSystem/blob/velocity-3.3.0)