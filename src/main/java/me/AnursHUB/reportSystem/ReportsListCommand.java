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

public class ReportsListCommand implements SimpleCommand {

    private final ReportSystem plugin;

    public ReportsListCommand(ReportSystem plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Invocation invocation) {
        if (plugin.getDatabase() == null) {
            invocation.source().sendMessage(color(getMsg("messages.db-error", "&cError: database is not connected!")));
            return;
        }

        CommandSource source = invocation.source();
        if (!source.hasPermission("reportsystem.admin")) {
            source.sendMessage(color(getMsg("messages.no-permission", "&cYou do not have permission to do that!")));
            return;
        }

        String[] args = invocation.arguments();

        if (args.length == 2 && args[0].equalsIgnoreCase("tp")) {
            if (!(source instanceof Player admin)) {
                source.sendMessage(color(getMsg("messages.admin-actions.tp-only-players", "&cTeleportation is only available for players!")));
                return;
            }
            teleportAdminToTarget(admin, args[1]);
            return;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("clear")) {
            String target = args[1];
            plugin.getDatabase().deleteReportsByTarget(target).thenRun(() -> {
                String msg = getMsg("messages.admin-actions.cleared", "&aAll reports against &e%target% &ahave been deleted!")
                        .replace("%target%", target);
                source.sendMessage(color(getPrefix() + msg));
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
            String msg = getMsg("messages.admin-actions.tp-offline", "&cPlayer &e%target% &cis currently offline!")
                    .replace("%target%", targetName);
            admin.sendMessage(color(getPrefix() + msg));
            return;
        }

        Player target = targetOpt.get();
        Optional<ServerConnection> targetConnOpt = target.getCurrentServer();
        if (targetConnOpt.isEmpty()) {
            admin.sendMessage(color(getPrefix() + getMsg("messages.admin-actions.tp-no-server", "&cCould not determine the player's server!")));
            return;
        }

        RegisteredServer targetServer = targetConnOpt.get().getServer();
        String serverName = targetServer.getServerInfo().getName();
        String currentAdminServer = admin.getCurrentServer()
                .map(c -> c.getServerInfo().getName())
                .orElse("");

        if (currentAdminServer.equals(serverName)) {
            admin.spoofChatInput("/stp " + target.getUsername());
        } else {
            String connectingMsg = getMsg("messages.admin-actions.tp-connecting", "&eConnecting to server &b%server%&e...")
                    .replace("%server%", serverName);
            admin.sendMessage(color(getPrefix() + connectingMsg));

            sendTeleportPacket(targetServer, admin.getUsername(), target.getUsername());

            admin.createConnectionRequest(targetServer).connect().thenAccept(result -> {
                if (!result.isSuccessful()) {
                    admin.sendMessage(color(getPrefix() + getMsg("messages.admin-actions.tp-failed", "&cFailed to connect to the player's server!")));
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
                source.sendMessage(color(getPrefix() + getMsg("messages.reports-empty", "&aThere are no active reports!")));
                return;
            }

            source.sendMessage(color(getMsg("messages.reports-list.header", "&6&l=== Reported Players (Click to open) ===")));

            String onlineStatus = getMsg("messages.reports-list.status-online", "&a●");
            String offlineStatus = getMsg("messages.reports-list.status-offline", "&7●");
            String entryTemplate = getMsg("messages.reports-list.entry", " %status% &c&l%target% &7(reports: &e%count%&7) &a[Open]");
            String hoverTemplate = getMsg("messages.reports-list.entry-hover", "&eClick to view all reports against &c%target%");

            for (Map.Entry<String, List<DatabaseManager.ReportEntry>> entry : grouped.entrySet()) {
                String targetName = entry.getKey();
                int count = entry.getValue().size();
                boolean isOnline = plugin.getServer().getPlayer(targetName).isPresent();
                String status = isOnline ? onlineStatus : offlineStatus;

                String formattedLine = entryTemplate
                        .replace("%status%", status)
                        .replace("%target%", targetName)
                        .replace("%count%", String.valueOf(count));

                String formattedHover = hoverTemplate
                        .replace("%target%", targetName)
                        .replace("%count%", String.valueOf(count));

                Component line = color(formattedLine)
                        .hoverEvent(HoverEvent.showText(color(formattedHover)))
                        .clickEvent(ClickEvent.runCommand("/reports " + targetName));

                source.sendMessage(line);
            }
        });
    }

    private void showPlayerHistory(CommandSource source, String targetName) {
        plugin.getDatabase().getReportsByTarget(targetName).thenAccept(reports -> {
            if (reports.isEmpty()) {
                String emptyMsg = getMsg("messages.player-history.empty", "&ePlayer &c%target% &ehas no active reports.")
                        .replace("%target%", targetName);
                source.sendMessage(color(getPrefix() + emptyMsg));
                return;
            }

            String header = getMsg("messages.player-history.header", "&6&l=== Reports against &c&l%target% &6&l===")
                    .replace("%target%", targetName);
            source.sendMessage(color(header));

            String pattern = plugin.getConfig().getString("settings.date-format", "dd.MM HH:mm");
            SimpleDateFormat dateFormat = new SimpleDateFormat(pattern);
            String entryTemplate = getMsg("messages.player-history.entry", " &7[%time%] &8[&b%server%&8] &e%sender%&7: &f%reason%");

            for (DatabaseManager.ReportEntry report : reports) {
                String time = dateFormat.format(new Date(report.timestamp()));
                String text = entryTemplate
                        .replace("%time%", time)
                        .replace("%server%", report.server())
                        .replace("%sender%", report.sender())
                        .replace("%reason%", report.reason())
                        .replace("%target%", targetName);
                source.sendMessage(color(text));
            }

            String backText = getMsg("messages.player-history.btn-back", "&e[« Back]");
            String backHover = getMsg("messages.player-history.btn-back-hover", "&7Return to all players");

            Component buttons = color(backText)
                    .hoverEvent(HoverEvent.showText(color(backHover)))
                    .clickEvent(ClickEvent.runCommand("/reports"));

            boolean tpEnabled = plugin.getConfig().getBoolean("settings.teleport-enabled", false);
            boolean targetOnline = plugin.getServer().getPlayer(targetName).isPresent();

            if (tpEnabled && targetOnline) {
                String tpText = getMsg("messages.player-history.btn-tp", "  &b[➤ Teleport]")
                        .replace("%target%", targetName);
                String tpHover = getMsg("messages.player-history.btn-tp-hover", "&bEnable Spectator and TP to &e%target%")
                        .replace("%target%", targetName);

                Component tpBtn = color(tpText)
                        .hoverEvent(HoverEvent.showText(color(tpHover)))
                        .clickEvent(ClickEvent.runCommand("/reports tp " + targetName));
                buttons = buttons.append(tpBtn);
            }

            String clearText = getMsg("messages.player-history.btn-clear", "  &c[✖ Close reports]")
                    .replace("%target%", targetName);
            String clearHover = getMsg("messages.player-history.btn-clear-hover", "&cDelete all reports against &e%target%")
                    .replace("%target%", targetName);

            Component clearBtn = color(clearText)
                    .hoverEvent(HoverEvent.showText(color(clearHover)))
                    .clickEvent(ClickEvent.runCommand("/reports clear " + targetName));
            source.sendMessage(buttons.append(clearBtn));
        });
    }
    private String getPrefix() {
        return plugin.getConfig().getString("messages.prefix", "&c[Report] &r");
    }
    private String getMsg(String path, String def) {
        return plugin.getConfig().getString(path, def);
    }
    private Component color(String text) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }
}