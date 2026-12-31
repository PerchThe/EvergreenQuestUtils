package ever.green.questutils.type;

import com.leonardobishop.quests.bukkit.BukkitQuestsPlugin;
import com.leonardobishop.quests.bukkit.tasktype.BukkitTaskType;
import com.leonardobishop.quests.bukkit.util.TaskUtils;
import com.leonardobishop.quests.bukkit.util.constraint.TaskConstraintSet;
import com.leonardobishop.quests.common.player.QPlayer;
import com.leonardobishop.quests.common.player.questprogressfile.TaskProgress;
import com.leonardobishop.quests.common.quest.Quest;
import com.leonardobishop.quests.common.quest.Task;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import java.util.Locale;
import java.util.Set;

public final class ChatTaskType extends BukkitTaskType {

    private static final Set<String> CHANNEL_CHAT_COMMANDS = Set.of(
            "/g", "/global", "/l", "/local"
    );

    private final BukkitQuestsPlugin plugin;

    public ChatTaskType(BukkitQuestsPlugin plugin) {
        super("chat", "<built-in>", "Send a specific message in chat.");
        this.plugin = plugin;
        super.addConfigValidator(TaskUtils.useRequiredConfigValidator(this, "message", "messages"));
        super.addConfigValidator(TaskUtils.useBooleanConfigValidator(this, "ignore-case"));
        super.addConfigValidator(TaskUtils.useEnumConfigValidator(this, TaskUtils.StringMatchMode.class, "message-match-mode", "message-match-modes", true));
    }

    /**
     * Run at NORMAL priority (after anti-spam/mute checks, BEFORE EvergreenChat cancels AsyncPlayerChatEvent at HIGHEST).
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (player.hasMetadata("NPC")) {
            return;
        }
        String message = event.getMessage();
        Runnable taskRunner = () -> processChat(player, message);
        if (Bukkit.isPrimaryThread()) {
            taskRunner.run();
        } else {
            Bukkit.getScheduler().runTask(this.plugin, taskRunner);
        }
    }

    /**
     * Also support EvergreenChat channel-prefix commands (/g <msg>, /l <msg>, /global <msg>, /local <msg>),
     * which bypass AsyncPlayerChatEvent.
     */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onChannelChatCommand(PlayerCommandPreprocessEvent event) {
        Player player = event.getPlayer();
        if (player.hasMetadata("NPC")) {
            return;
        }
        String raw = event.getMessage();
        int space = raw.indexOf(' ');
        if (space <= 0 || space + 1 >= raw.length()) {
            return;
        }
        String cmd = raw.substring(0, space).toLowerCase(Locale.ROOT);
        if (!CHANNEL_CHAT_COMMANDS.contains(cmd)) {
            return;
        }
        String message = raw.substring(space + 1).trim();
        if (message.isEmpty()) {
            return;
        }
        processChat(player, message);
    }

    private void processChat(Player player, String message) {
        if (!player.isOnline() || player.hasMetadata("NPC")) {
            return;
        }
        QPlayer qPlayer = this.plugin.getPlayerManager().getPlayer(player.getUniqueId());
        if (qPlayer == null) {
            return;
        }
        for (TaskUtils.PendingTask pendingTask : TaskUtils.getApplicableTasks(player, qPlayer, this, TaskConstraintSet.ALL)) {
            Quest quest = pendingTask.quest();
            Task task = pendingTask.task();
            TaskProgress taskProgress = pendingTask.taskProgress();
            super.debug("Player sent chat message '" + message + "'", quest.getId(), task.getId(), player.getUniqueId());
            boolean ignoreCase = TaskUtils.getConfigBoolean(task, "ignore-case");
            if (!TaskUtils.matchString(this, pendingTask, message, player.getUniqueId(), "message", "messages", false, "message-match-mode", ignoreCase)) {
                super.debug("Message does not match requirements, continuing...", quest.getId(), task.getId(), player.getUniqueId());
                continue;
            }
            super.debug("Marking chat task as complete", quest.getId(), task.getId(), player.getUniqueId());
            taskProgress.setCompleted(true);
        }
    }
}
