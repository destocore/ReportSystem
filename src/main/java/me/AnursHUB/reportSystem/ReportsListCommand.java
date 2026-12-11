package me.AnursHUB.reportSystem;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

public class ReportsListCommand implements SimpleCommand {

    private final ReportSystem plugin;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM HH:mm");

    public ReportsListCommand(ReportSystem plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Invocation invocation) {
        if (plugin.getDatabase() == null) {
            invocation.source().sendMessage(color("&cОшибка: база данных не подключена!"));
            return;
        }

        CommandSource source = invocation.source();
        if (!source.hasPermission("reportsystem.admin")) {
            source.sendMessage(color(plugin.getConfig().getString("messages.no-permission")));
            return;
        }

        String[] args = invocation.arguments();

        if (args.length == 2 && args[0].equalsIgnoreCase("tp")) {
            if (!(source instanceof Player admin)) {
                source.sendMessage(color("&cТелепортация доступна только игрокам!"));
                return;
            }
            teleportAdminToTarget(admin, args[1]);
            return;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("clear")) {
            String target = args[1];
            plugin.getDatabase().deleteReportsByTarget(target).thenRun(() -> {
                source.sendMessage(color(getPrefix() + "&aВсе жалобы на игрока &e" + target + " &aуспешно удалены!"));
                showPlayersList(source);
            });
            return;
        }

        if (args.length == 1) {
            showPlayerHistory(source, args[0]);
            return;
        }

        showPlayersList(source);
    }

    private void teleportAdminToTarget(Player admin, String targetName) {
        Optional<Player> targetOpt = plugin.getServer().getPlayer(targetName);
        if (targetOpt.isEmpty()) {
            admin.sendMessage(color(getPrefix() + "&cИгрок &e" + targetName + " &cсейчас не в сети!"));
            return;
        }

        Player target = targetOpt.get();
        Optional<ServerConnection> targetConnOpt = target.getCurrentServer();
        if (targetConnOpt.isEmpty()) {
            admin.sendMessage(color(getPrefix() + "&cНе удалось определить сервер игрока!"));
            return;
        }

        RegisteredServer targetServer = targetConnOpt.get().getServer();
        String currentAdminServer = admin.getCurrentServer()
                .map(c -> c.getServerInfo().getName())
                .orElse("");

        if (currentAdminServer.equals(targetServer.getServerInfo().getName())) {
            admin.spoofChatInput("/stp " + target.getUsername());
        } else {
            admin.sendMessage(color(getPrefix() + "&eПереходим на сервер &b" + targetServer.getServerInfo().getName() + "&e..."));
            admin.createConnectionRequest(targetServer).connect().thenAccept(result -> {
                if (result.isSuccessful()) {
                    plugin.getServer().getScheduler().buildTask(plugin, () ->
                            admin.spoofChatInput("/stp " + target.getUsername())
                    ).delay(1500, TimeUnit.MILLISECONDS).schedule();
                } else {
                    admin.sendMessage(color(getPrefix() + "&cНе удалось подключиться к серверу игрока!"));
                }
            });
        }
    }

    private void sendTeleportPacket(RegisteredServer server, String adminName, String targetName) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF(adminName);
        out.writeUTF(targetName);
        server.sendPluginMessage(ReportSystem.TELEPORT_CHANNEL, out.toByteArray());
    }

    private void showPlayersList(CommandSource source) {
        plugin.getDatabase().getGroupedReports().thenAccept(grouped -> {
            if (grouped.isEmpty()) {
                source.sendMessage(color(getPrefix() + plugin.getConfig().getString("messages.reports-empty")));
                return;
            }

            source.sendMessage(color("&6&l=== Список нарушителей (нажмите на ник) ==="));

            for (Map.Entry<String, List<DatabaseManager.ReportEntry>> entry : grouped.entrySet()) {
                String targetName = entry.getKey();
                int count = entry.getValue().size();
                boolean isOnline = plugin.getServer().getPlayer(targetName).isPresent();
                String status = isOnline ? "&a●" : "&7●";

                Component line = color(" " + status + " &c&l" + targetName + " &7(жалоб: &e" + count + "&7) &a[Открыть]")
                        .hoverEvent(HoverEvent.showText(color("&eНажмите, чтобы посмотреть все жалобы на &c" + targetName)))
                        .clickEvent(ClickEvent.runCommand("/reports " + targetName));

                source.sendMessage(line);
            }
        });
    }

    private void showPlayerHistory(CommandSource source, String targetName) {
        plugin.getDatabase().getReportsByTarget(targetName).thenAccept(reports -> {
            if (reports.isEmpty()) {
                source.sendMessage(color(getPrefix() + "&eНа игрока &c" + targetName + " &eнет активных жалоб."));
                return;
            }

            source.sendMessage(color("&6&l=== Жалобы на игрока &c&l" + targetName + " &6&l==="));

            for (DatabaseManager.ReportEntry report : reports) {
                String time = dateFormat.format(new Date(report.timestamp()));
                String text = String.format(
                        " &7[%s] &8[&b%s&8] &e%s&7: &f%s",
                        time,
                        report.server(),
                        report.sender(),
                        report.reason()
                );
                source.sendMessage(color(text));
            }

            Component buttons = color("&e[« Назад]")
                    .hoverEvent(HoverEvent.showText(color("&7Вернуться ко всем игрокам")))
                    .clickEvent(ClickEvent.runCommand("/reports"));

            boolean tpEnabled = plugin.getConfig().getBoolean("settings.teleport-enabled", false);
            boolean targetOnline = plugin.getServer().getPlayer(targetName).isPresent();

            if (tpEnabled && targetOnline) {
                Component tpBtn = color("  &b[➤ Телепортироваться]")
                        .hoverEvent(HoverEvent.showText(color("&bВключить Spectator и ТП к &e" + targetName)))
                        .clickEvent(ClickEvent.runCommand("/reports tp " + targetName));
                buttons = buttons.append(tpBtn);
            }

            Component clearBtn = color("  &c[✖ Закрыть жалобы]")
                    .hoverEvent(HoverEvent.showText(color("&cУдалить все жалобы на игрока &e" + targetName)))
                    .clickEvent(ClickEvent.runCommand("/reports clear " + targetName));

            source.sendMessage(buttons.append(clearBtn));
        });
    }

    private String getPrefix() {
        return plugin.getConfig().getString("messages.prefix", "&c[Report] ");
    }

    private Component color(String text) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }
}
