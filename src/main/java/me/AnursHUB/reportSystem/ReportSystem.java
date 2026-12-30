package me.AnursHUB.reportSystem;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;

public class ReportSystem {

    @Inject
    private ProxyServer server;

    @Inject
    private Logger logger;

    @Inject
    @DataDirectory
    private Path dataDirectory;

    private ConfigMananger config;
    private DatabaseManager database;
    public static final MinecraftChannelIdentifier TELEPORT_CHANNEL =
            MinecraftChannelIdentifier.from("reportsystem:teleport");

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        this.config = new ConfigMananger(dataDirectory, "config.yml");
        server.getChannelRegistrar().register(TELEPORT_CHANNEL);

        CommandManager commandManager = server.getCommandManager();
        commandManager.register(
                commandManager.metaBuilder("report").plugin(this).build(),
                new ReportCommand(this)
        );
        commandManager.register(
                commandManager.metaBuilder("reports").plugin(this).build(),
                new ReportsListCommand(this)
        );

        this.database = new DatabaseManager(this, dataDirectory);

        logger.info("ReportSystem is working!");

        // Асинхронная проверка обновлений (не тормозит запуск Velocity)
        CompletableFuture.runAsync(() -> {
            UpdateChecker checker = new UpdateChecker(this);
            String updateUrl = checker.updateCheck(
                    "https://raw.githubusercontent.com/destocore/ReportSystem/refs/heads/master/.data/LastVersion.txt",
                    "https://github.com/destocore/ReportSystem/releases/latest"
            );
            if (updateUrl != null) {
                logger.info("New version available! Download: {}", updateUrl);
            }
        });
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        if (database != null) {
            database.close();
        }
    }

    public ProxyServer getServer() {
        return server;
    }

    public Logger getLogger() {
        return logger;
    }

    public ConfigMananger getConfig() {
        return config;
    }

    public DatabaseManager getDatabase() {
        return database;
    }
}
