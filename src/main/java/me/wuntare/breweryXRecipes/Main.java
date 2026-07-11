package me.wuntare.breweryXRecipes;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Objects;

public class Main extends JavaPlugin {

    private boolean breweryEnabled = false;
    private static Main instance;
    private FileConfiguration langConfig;

    @Override
    public void onEnable() {
        if (getServer().getPluginManager().isPluginEnabled("BreweryX")) {
            String minVersion = "3.6.5";
            String currentVersion = Objects.requireNonNull(getServer().getPluginManager().getPlugin("BreweryX")).getPluginMeta().getVersion();

            if (compareVersions(currentVersion, minVersion) < 0) {
                getLogger().severe("§cYour BreweryX version (" + currentVersion + ") is too old!");
                getLogger().severe("§cMinimal version is " + minVersion);
                getServer().getPluginManager().disablePlugin(this);
                return;
            }

            getLogger().info("BreweryX has find! Joining to API...");
            breweryEnabled = true;

            if (this.isBreweryEnabled()) {
                instance = this;
                saveDefaultConfig();
                saveResourceIfNotExists("languages/ru.yml");
                saveResourceIfNotExists("languages/en.yml");

                loadLanguage();

                if (this.getCommand("breweryrecipe") != null)
                    Objects.requireNonNull(this.getCommand("breweryrecipe")).setExecutor(new RecipeCommand());
            }
        } else {
            getLogger().warning("BreweryX has not find! This plugin-addon will not work!");
        }
    }

    public void loadLanguage() {
        reloadConfig();
        String lang = getConfig().getString("language", "en");
        File langFile = new File(getDataFolder(), "languages/" + lang + ".yml");

        if (!langFile.exists()) {
            langFile = new File(getDataFolder(), "languages/en.yml");
        }
        langConfig = YamlConfiguration.loadConfiguration(langFile);
    }

    private void saveResourceIfNotExists(String resourceName) {
        File file = new File(getDataFolder(), resourceName);
        if (!file.exists()) {
            saveResource(resourceName, false);
        }
    }
    private int compareVersions(String v1, String v2) {
        String cleanV1 = v1.split("-")[0];
        String cleanV2 = v2.split("-")[0];

        String[] vals1 = cleanV1.split("\\.");
        String[] vals2 = cleanV2.split("\\.");

        int i = 0;
        while (i < vals1.length && i < vals2.length && vals1[i].equals(vals2[i])) {
            i++;
        }

        if (i < vals1.length && i < vals2.length) {
            try {
                int num1 = Integer.parseInt(vals1[i]);
                int num2 = Integer.parseInt(vals2[i]);
                return Integer.compare(num1, num2);
            } catch (NumberFormatException e) {
                return vals1[i].compareTo(vals2[i]);
            }
        }

        return Integer.compare(vals1.length, vals2.length);
    }

    public static Main getInstance() {
        return instance;
    }
    public boolean isBreweryEnabled() {
        return breweryEnabled;
    }
    public FileConfiguration getLang() {
        return langConfig;
    }
}
