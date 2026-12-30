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
            invocation.source().sendMessage(color(getMsg("messages.db-error", "&cError: database is not connected!")));
            return;
        }

        if (!(invocation.source() instanceof Player sender)) {
            invocation.source().sendMessage(color(getMsg("messages.only-players", "&cOnly players can execute this command!")));
            return;
        }

        String[] args = invocation.arguments();
        if (args.length < 2) {
            sender.sendMessage(color(getPrefix() + getMsg("messages.usage-report", "&eUsage: /report <player> <reason>")));
            return;
        }

        String targetName = args[0];
        Optional<Player> targetOpt = plugin.getServer().getPlayer(targetName);

        if (targetOpt.isEmpty()) {
            String msg = getMsg("messages.player-offline", "&cPlayer &e%player% &cis currently offline!")
                    .replace("%player%", targetName);
            sender.sendMessage(color(getPrefix() + msg));
            return;
        }

        Player target = targetOpt.get();
        if (target.getUniqueId().equals(sender.getUniqueId())) {
            sender.sendMessage(color(getPrefix() + getMsg("messages.self-report", "&cYou cannot report yourself!")));
            return;
        }

        String reason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));

        String unknownServer = getMsg("messages.unknown-server", "Unknown");
        String serverName = sender.getCurrentServer()
                .map(conn -> conn.getServerInfo().getName())
                .orElse(unknownServer);

        plugin.getDatabase().addReport(sender.getUsername(), target.getUsername(), reason, serverName).thenRun(() -> {
            String sentMsg = getMsg("messages.report-sent", "&aYour report against &e%target% &ahas been submitted! Reason: &f%reason%")
                    .replace("%target%", target.getUsername())
                    .replace("%reason%", reason);
            sender.sendMessage(color(getPrefix() + sentMsg));

            String notifyText = getMsg("messages.admin-notify.text", "&c[New Report] &e%sender% &7-> &c%target%&7: &f%reason% &7[&b%server%&7]")
                    .replace("%sender%", sender.getUsername())
                    .replace("%target%", target.getUsername())
                    .replace("%reason%", reason)
                    .replace("%server%", serverName);

            String notifyHover = getMsg("messages.admin-notify.hover", "&eClick to view all reports against &c%target%")
                    .replace("%sender%", sender.getUsername())
                    .replace("%target%", target.getUsername())
                    .replace("%reason%", reason)
                    .replace("%server%", serverName);

            Component alert = color(notifyText)
                    .hoverEvent(HoverEvent.showText(color(notifyHover)))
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
        return plugin.getConfig().getString("messages.prefix", "&c[Report] &r");
    }

    private String getMsg(String path, String def) {
        return plugin.getConfig().getString(path, def);
    }

    private Component color(String text) {
        return LegacyComponentSerializer.legacyAmpersand().deserialize(text);
    }
}
