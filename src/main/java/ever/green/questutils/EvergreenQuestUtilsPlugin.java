package ever.green.questutils;

import com.leonardobishop.quests.bukkit.BukkitQuestsPlugin;
import com.leonardobishop.quests.bukkit.tasktype.BukkitTaskType;
import com.leonardobishop.quests.bukkit.tasktype.BukkitTaskTypeManager;
import com.leonardobishop.quests.common.plugin.Quests;
import ever.green.questutils.type.ChatTaskType;
import ever.green.questutils.type.DisguiseKillTaskType;
import ever.green.questutils.type.DyingTaskType;
import ever.green.questutils.type.EntityInteractionTaskType;
import ever.green.questutils.type.HoneyBottlingTaskType;
import ever.green.questutils.type.PistonPushingTaskType;
import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/**
 * Standalone plugin registering Evergreen's 6 custom Quests task types.
 * Kept intentionally separate from PerchExtras because Quests permanently closes
 * task-type registration on tick 1 — hot-reloading PerchExtras will never break quests.
 */
public final class EvergreenQuestUtilsPlugin extends JavaPlugin {

    private final List<BukkitTaskType> registered = new ArrayList<>();

    @Override
    public void onEnable() {
        Plugin raw = Bukkit.getPluginManager().getPlugin("Quests");
        if (!(raw instanceof BukkitQuestsPlugin questsPlugin)) {
            getLogger().warning("Quests plugin not found or incompatible; disabling EvergreenQuestUtils.");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }
        BukkitTaskTypeManager taskTypeManager = (BukkitTaskTypeManager) ((Quests) questsPlugin).getTaskTypeManager();
        if (taskTypeManager == null || !taskTypeManager.areRegistrationsOpen()) {
            getLogger().warning("Quests task type registrations are already closed; cannot register task types until next server restart.");
            return;
        }

        registered.clear();
        List<BukkitTaskType> types = List.of(
                new ChatTaskType(questsPlugin),
                new EntityInteractionTaskType(questsPlugin),
                new HoneyBottlingTaskType(questsPlugin),
                new DisguiseKillTaskType(questsPlugin),
                new DyingTaskType(questsPlugin),
                new PistonPushingTaskType(questsPlugin)
        );
        for (BukkitTaskType type : types) {
            taskTypeManager.registerTaskType(type);
            registered.add(type);
        }
        getLogger().info("Registered " + registered.size() + " custom Quests task types (chat, entityinteraction, honeybottling, disguisekill, dying, pistonpushing).");
    }

    @Override
    public void onDisable() {
        for (BukkitTaskType type : registered) {
            try {
                HandlerList.unregisterAll(type);
            } catch (Throwable ignored) {
            }
        }
        registered.clear();
    }
}
