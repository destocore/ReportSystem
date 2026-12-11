package me.AnursHUB.reportSystem;

import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ConfigMananger {

    private final Path filePath;
    private final String resourceName;
    private final Yaml yaml;
    private Map<String, Object> data = new LinkedHashMap<>();

    public ConfigMananger(Path dataDirectory, String fileName) {
        this.filePath = dataDirectory.resolve(fileName);
        this.resourceName = fileName;

        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setPrettyFlow(true);
        this.yaml = new Yaml(options);

        saveDefaultConfig();
        reload();
    }

    public void saveDefaultConfig() {
        try {
            if (Files.notExists(filePath.getParent())) {
                Files.createDirectories(filePath.getParent());
            }
            if (Files.notExists(filePath)) {
                try (InputStream in = getClass().getClassLoader().getResourceAsStream(resourceName)) {
                    if (in != null) {
                        Files.copy(in, filePath);
                    } else {
                        Files.createFile(filePath);
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void reload() {
        try (InputStream in = Files.newInputStream(filePath);
             Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            Map<String, Object> loaded = yaml.load(reader);
            this.data = (loaded != null) ? loaded : new LinkedHashMap<>();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void save() {
        try (Writer writer = new OutputStreamWriter(Files.newOutputStream(filePath), StandardCharsets.UTF_8)) {
            yaml.dump(data, writer);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    private Object getByPath(String path) {
        String[] keys = path.split("\\.");
        Map<String, Object> current = data;
        for (int i = 0; i < keys.length - 1; i++) {
            Object next = current.get(keys[i]);
            if (!(next instanceof Map)) return null;
            current = (Map<String, Object>) next;
        }
        return current.get(keys[keys.length - 1]);
    }

    @SuppressWarnings("unchecked")
    public void set(String path, Object value) {
        String[] keys = path.split("\\.");
        Map<String, Object> current = data;
        for (int i = 0; i < keys.length - 1; i++) {
            current = (Map<String, Object>) current.computeIfAbsent(keys[i], k -> new LinkedHashMap<>());
        }
        if (value == null) {
            current.remove(keys[keys.length - 1]);
        } else {
            current.put(keys[keys.length - 1], value);
        }
    }

    public String getString(String path) {
        return getString(path, null);
    }

    public String getString(String path, String def) {
        Object val = getByPath(path);
        return val != null ? String.valueOf(val) : def;
    }

    public int getInt(String path) {
        return getInt(path, 0);
    }

    public int getInt(String path, int def) {
        Object val = getByPath(path);
        return (val instanceof Number) ? ((Number) val).intValue() : def;
    }

    public boolean getBoolean(String path) {
        return getBoolean(path, false);
    }

    public boolean getBoolean(String path, boolean def) {
        Object val = getByPath(path);
        return (val instanceof Boolean) ? (Boolean) val : def;
    }

    @SuppressWarnings("unchecked")
    public List<String> getStringList(String path) {
        Object val = getByPath(path);
        if (val instanceof List) {
            List<String> list = new ArrayList<>();
            for (Object item : (List<Object>) val) {
                list.add(String.valueOf(item));
            }
            return list;
        }
        return new ArrayList<>();
    }
}
