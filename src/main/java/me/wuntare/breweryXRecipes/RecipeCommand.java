package me.wuntare.breweryXRecipes;

import com.dre.brewery.BarrelWoodType;
import com.dre.brewery.recipe.BRecipe;
import com.dre.brewery.recipe.RecipeItem;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class RecipeCommand implements CommandExecutor, TabCompleter {
    private final MiniMessage mm = MiniMessage.miniMessage();

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        FileConfiguration lang = Main.getInstance().getLang();

        if (args.length == 0) {
            String usageMsg = lang.getString("usage", "<red>Usage: /%label% <name></red>")
                    .replace("%label%", label);
            sender.sendMessage(mm.deserialize(usageMsg));
            return true;
        }

        if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("breweryxrecipes.reload")) {
                String noPermMsg = lang.getString("no_permission", "<red>You do not have permission to execute this command.</red>");
                sender.sendMessage(mm.deserialize(noPermMsg));
                return true;
            }

            Main.getInstance().loadLanguage();

            String reloadedMsg = lang.getString("reloaded", "<green>BreweryXRecipes has been reloaded!</green>");
            sender.sendMessage(mm.deserialize(reloadedMsg));
            return true;
        }

        String rawSearchName = String.join(" ", args);
        String searchName = org.bukkit.ChatColor.stripColor(rawSearchName).trim();

        BRecipe foundRecipe = null;
        for (BRecipe recipe : BRecipe.getAllRecipes()) {
            if (recipe.getName() != null && recipe.getName().length > 0) {
                for (String sysName : recipe.getName()) {
                    if (sysName == null) continue;

                    String cleanSysName = org.bukkit.ChatColor.stripColor(sysName)
                            .replaceAll("(?i)&[0-9a-fk-or]", "")
                            .replaceAll("&#[A-Fa-f0-9]{6}", "")
                            .replaceAll("<[^>]*>", "")
                            .toLowerCase()
                            .trim();

                    String cleanSearchName = searchName.toLowerCase().trim();

                    if (cleanSysName.equals(cleanSearchName)) {
                        foundRecipe = recipe;
                        break;
                    }
                }
            }
            if (foundRecipe != null) break;
        }

        if (foundRecipe == null) {
            String notFoundMsg = lang.getString("not_found", "<red>Recipe not found</red>")
                    .replace("%search%", searchName);
            sender.sendMessage(mm.deserialize(notFoundMsg));
            return true;
        }

        String[] allNames = foundRecipe.getName();
        List<String> translatedParts = new ArrayList<>();
        String cleanSearch = searchName.toLowerCase().trim();

        for (String rawPart : allNames) {
            if (rawPart == null) continue;
            String cleanPart = org.bukkit.ChatColor.stripColor(rawPart).trim();
            if (cleanPart.isEmpty()) continue;

            String uncoloredPart = cleanPart.replaceAll("(?i)&[0-9a-fk-or]", "");
            String langKey = "ingredients." + uncoloredPart.toUpperCase().replace(" ", "_");

            String translatedPart = lang.contains(langKey) ? lang.getString(langKey) : cleanPart;

            String plainTranslated = org.bukkit.ChatColor.stripColor(translatedPart)
                    .replaceAll("<[^>]*>", "")
                    .toLowerCase()
                    .trim();

            if (cleanPart.toLowerCase().equals(cleanSearch) || plainTranslated.equals(cleanSearch)) {
                translatedParts.add("<b>" + translatedPart + "</b>");
            } else {
                translatedParts.add(translatedPart);
            }
        }

        String finalNameDisplay = translatedParts.isEmpty() ? "Unknown drink" : String.join(" / ", translatedParts);

        int brewTime = foundRecipe.getCookingTime();
        int distills = foundRecipe.getDistillruns();
        int age = foundRecipe.getAge();
        BarrelWoodType woodId = foundRecipe.getWood();
        List<RecipeItem> ingredients = foundRecipe.getIngredients();

        StringBuilder ingList = new StringBuilder();
        for (RecipeItem item : ingredients) {
            String itemName = "Unknown item";

            if (item.getClass().getSimpleName().contains("PluginItem") || item.toString().contains("PluginItem")) {
                try {
                    java.lang.reflect.Field itemIdField = null;
                    Class<?> currentClass = item.getClass();
                    while (currentClass != null && currentClass != Object.class) {
                        try {
                            itemIdField = currentClass.getDeclaredField("itemId");
                            break;
                        } catch (NoSuchFieldException e) {
                            currentClass = currentClass.getSuperclass();
                        }
                    }

                    if (itemIdField != null) {
                        itemIdField.setAccessible(true);
                        Object value = itemIdField.get(item);
                        if (value != null) {
                            String rawId = value.toString();
                            String cleanId = rawId.replaceAll("(?i)&[0-9a-fk-or]", "").toUpperCase().replace(" ", "_");
                            itemName = lang.getString("ingredients." + cleanId, rawId);
                        }
                    }
                } catch (Exception e) {
                    itemName = "Error";
                }
            }
            else if (item.getConfigId() != null && !item.getConfigId().isEmpty()) {
                String rawConfigId = org.bukkit.ChatColor.stripColor(item.getConfigId()).trim();
                String cleanConfigId = rawConfigId.replaceAll("(?i)&[0-9a-fk-or]", "").toUpperCase().replace(" ", "_");
                itemName = lang.getString("ingredients." + cleanConfigId, rawConfigId);
            }
            else if (item.getMaterials() != null && !item.getMaterials().isEmpty()) {
                Material mat = item.getMaterials().iterator().next();
                String matName = mat.name().toLowerCase().replace("_", " ");
                itemName = lang.getString("ingredients." + mat.name().toUpperCase(), matName);
            }

            if (itemName != null && itemName.length() > 1) {
                if (!itemName.startsWith("<")) {
                    itemName = itemName.substring(0, 1).toUpperCase() + itemName.substring(1);
                }
            }

            String ingLine = lang.getString("ingredient_format", "- %item% x%amount%")
                    .replace("%item%", itemName)
                    .replace("%amount%", String.valueOf(item.getAmount()));
            ingList.append(ingLine).append("\n");
        }

        String woodKey = woodId != null ? woodId.toString().toUpperCase() : "ANY";
        String woodName = lang.getString("barrels." + woodKey, "Custom barrel (" + woodKey + ")");

        sender.sendMessage(mm.deserialize(lang.getString("prefix")));
        sender.sendMessage(mm.deserialize(lang.getString("drink").replace("%drink%", finalNameDisplay)));
        sender.sendMessage(mm.deserialize(lang.getString("ingredients_title")));
        sender.sendMessage(mm.deserialize(ingList.toString().trim()));
        sender.sendMessage(mm.deserialize(lang.getString("brew_time").replace("%time%", String.valueOf(brewTime))));
        sender.sendMessage(mm.deserialize(lang.getString("distill_time").replace("%runs%", String.valueOf(distills))));
        sender.sendMessage(mm.deserialize(lang.getString("age_time").replace("%age%", String.valueOf(age))));

        if (age > 0) {
            sender.sendMessage(mm.deserialize(lang.getString("barrel_type").replace("%type%", woodName)));
        } else {
            sender.sendMessage(mm.deserialize(lang.getString("barrel_type").replace("%type%", lang.getString("not_required"))));
        }

        sender.sendMessage(mm.deserialize(lang.getString("prefix")));

        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> completions = new ArrayList<>();

        String currentInput = String.join(" ", args).toLowerCase();

        if (args.length == 1 && sender.hasPermission("breweryxrecipes.reload") && "reload".startsWith(currentInput)) {
            completions.add("reload");
        }

        for (BRecipe recipe : BRecipe.getAllRecipes()) {
            if (recipe.getName() != null && recipe.getName().length > 0) {
                for (String rName : recipe.getName()) {
                    if (rName == null) continue;

                    String cleanName = cleanString(rName);

                    if (cleanName.isEmpty()) continue;

                    if (cleanName.toLowerCase().startsWith(currentInput) && !completions.contains(cleanName)) {
                        completions.add(cleanName);
                    }
                }
            }
        }
        return completions;
    }

    private String cleanString(String input) {
        if (input == null) return "";
        return input
                .replaceAll("(?i)&[0-9a-fk-or]", "")
                .replaceAll("(?i)§[0-9a-fk-or]", "")
                .replaceAll("&#[A-Fa-f0-9]{6}", "")
                .replaceAll("§x(§[A-Fa-f0-9]){6}", "")
                .replaceAll("<[^>]*>", "")
                .trim();
    }
}