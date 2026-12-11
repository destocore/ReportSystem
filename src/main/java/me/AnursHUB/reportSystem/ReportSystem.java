package me.AnursHUB.reportSystem;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import org.slf4j.Logger;

import java.nio.file.Path;

@Plugin(id = "reportsystem", name = "ReportSystem", version = "1.0")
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
        // Сначала регистрируем команды, чтобы они работали в любом случае
        CommandManager commandManager = server.getCommandManager();
        commandManager.register(
                commandManager.metaBuilder("report").plugin(this).build(),
                new ReportCommand(this)
        );
        commandManager.register(
                commandManager.metaBuilder("reports").plugin(this).build(),
                new ReportsListCommand(this)
        );

        // Потом подключаем базу данных
        this.database = new DatabaseManager(this, dataDirectory);

        logger.info("ReportSystem успешно запущен!");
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
