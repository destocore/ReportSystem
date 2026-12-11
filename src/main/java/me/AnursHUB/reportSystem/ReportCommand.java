package me.AnursHUB.reportSystem;

import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class ReportCommand implements SimpleCommand {

    private final ReportSystem plugin;

    public ReportCommand(ReportSystem plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(Invocation invocation) {
        if (plugin.getDatabase() == null) {
            invocation.source().sendMessage(color("&cОшибка: база данных не подключена!"));
            return;
        }

        if (!(invocation.source() instanceof Player sender)) {
            invocation.source().sendMessage(color(plugin.getConfig().getString("messages.only-players")));
            return;
        }

        String[] args = invocation.arguments();
        if (args.length < 2) {
            sender.sendMessage(color(getPrefix() + plugin.getConfig().getString("messages.usage-report")));
            return;
        }

        String targetName = args[0];
        Optional<Player> targetOpt = plugin.getServer().getPlayer(targetName);

        if (targetOpt.isEmpty()) {
            String msg = plugin.getConfig().getString("messages.player-offline").replace("%player%", targetName);
            sender.sendMessage(color(getPrefix() + msg));
            return;
        }

        Player target = targetOpt.get();
        if (target.getUniqueId().equals(sender.getUniqueId())) {
            sender.sendMessage(color(getPrefix() + plugin.getConfig().getString("messages.self-report")));
            return;
        }

        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));

        String serverName = sender.getCurrentServer()
                .map(conn -> conn.getServerInfo().getName())
                .orElse("Неизвестно");

        plugin.getDatabase().addReport(sender.getUsername(), target.getUsername(), reason, serverName).thenRun(() -> {
            String sentMsg = plugin.getConfig().getString("messages.report-sent")
                    .replace("%target%", target.getUsername())
                    .replace("%reason%", reason);
            sender.sendMessage(color(getPrefix() + sentMsg));

            String notifyMsg = plugin.getConfig().getString("messages.admin-notify")
                    .replace("%sender%", sender.getUsername())
                    .replace("%target%", target.getUsername())
                    .replace("%reason%", reason)
                    .replace("%server%", serverName);

            Component alert = color(notifyMsg + " &7[&b" + serverName + "&7]")
                    .hoverEvent(HoverEvent.showText(color("&eНажмите, чтобы посмотреть жалобы на &c" + target.getUsername())))
                    .clickEvent(ClickEvent.runCommand("/reports " + target.getUsername()));

            for (Player online : plugin.getServer().getAllPlayers()) {
                if (online.hasPermission("reportsystem.admin")) {
                    online.sendMessage(alert);
                }
            }
        });
    }

    @Override
    public List<String> suggest(Invocation invocation) {
        String[] args = invocation.arguments();
        if (args.length <= 1) {
            String prefix = args.length == 1 ? args[0].toLowerCase() : "";
            return plugin.getServer().getAllPlayers().stream()
                    .map(Player::getUsername)
                    .filter(name -> name.toLowerCase().startsWith(prefix))
                    .collect(Collectors.toList());
        }
        return List.of();
    }

    private String getPrefix() {
        return plugin.getConfig().getString("messages.prefix", "&c[Report] ");
    }

    private Component color(String text) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }
}
