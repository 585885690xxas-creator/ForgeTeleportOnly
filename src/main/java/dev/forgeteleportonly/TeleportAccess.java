package dev.forgeteleportonly;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.util.List;
import java.util.function.Predicate;

/**
 * Relaxes the permission requirement of exactly two root nodes of the vanilla
 * command tree: "teleport" and "tp". The vanilla command implementation
 * (arguments, executors, children) is untouched.
 *
 * The requirement is what Brigadier uses both when executing a command and
 * when the server builds the command tree sent to the client, so changing it
 * fixes both execution and the "Unknown command" / missing suggestions issue.
 *
 * New requirement: (source's entity is a ServerPlayer) OR (original requirement).
 * No permission level is changed, no other node is touched.
 */
@Mod.EventBusSubscriber(modid = ForgeTeleportOnly.MOD_ID)
public final class TeleportAccess {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Field REQUIREMENT = findRequirementField();
    /** Prevents the re-executed command from being handled by this mod again. */
    private static final ThreadLocal<Boolean> RUNNING = ThreadLocal.withInitial(() -> false);

    private TeleportAccess() {
    }

    private static Field findRequirementField() {
        try {
            Field f = CommandNode.class.getDeclaredField("requirement");
            f.setAccessible(true);
            return f;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOGGER.error("[ForgeTeleportOnly] Cannot access Brigadier CommandNode.requirement; /tp and /teleport keep vanilla permissions", e);
            return null;
        }
    }

    /** Original requirement OR the source is a real player entity. */
    private record PlayerOrOriginal(Predicate<CommandSourceStack> original) implements Predicate<CommandSourceStack> {
        @Override
        public boolean test(CommandSourceStack source) {
            return source.getEntity() instanceof ServerPlayer || original.test(source);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (REQUIREMENT == null) {
            return;
        }
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        CommandNode<CommandSourceStack> root = dispatcher.getRoot();
        CommandNode<CommandSourceStack> teleport = root.getChild("teleport");
        CommandNode<CommandSourceStack> tp = root.getChild("tp");

        if (!(teleport instanceof LiteralCommandNode<CommandSourceStack>)) {
            LOGGER.warn("[ForgeTeleportOnly] Root node 'teleport' not found; nothing patched");
            return;
        }
        patch(teleport);

        // Vanilla registers /tp as a redirect to /teleport. Patch only if that is the case.
        if (tp instanceof LiteralCommandNode<CommandSourceStack> && tp.getRedirect() == teleport) {
            patch(tp);
        } else {
            LOGGER.warn("[ForgeTeleportOnly] Root node 'tp' is not a redirect to 'teleport'; /tp left unchanged");
        }
    }

    /**
     * Vanilla entity selectors (@s, @p, @a, @e, @r) require permission level 2 inside the
     * argument code. So, only for a /tp or /teleport typed by a real player without level 2,
     * the same command string is executed once through the normal vanilla pipeline with the
     * source raised to level 2 for that single execution. Nothing else is elevated: the first
     * parsed node must be the patched root node of tp/teleport, and the elevated source is
     * never stored or reused.
     */
    @SubscribeEvent
    public static void onCommand(CommandEvent event) {
        if (RUNNING.get()) {
            return;
        }
        ParseResults<CommandSourceStack> parse = event.getParseResults();
        CommandContextBuilder<CommandSourceStack> ctx = parse.getContext();
        CommandSourceStack source = ctx.getSource();
        if (!(source.getEntity() instanceof ServerPlayer) || source.hasPermission(2)) {
            return;
        }
        List<ParsedCommandNode<CommandSourceStack>> nodes = ctx.getNodes();
        if (nodes.isEmpty()) {
            return;
        }
        CommandNode<CommandSourceStack> first = nodes.get(0).getNode();
        CommandNode<CommandSourceStack> root = ctx.getRootNode();
        boolean isTeleportRoot = first == root.getChild("tp") || first == root.getChild("teleport");
        if (!isTeleportRoot || !(first.getRequirement() instanceof PlayerOrOriginal)) {
            return;
        }
        event.setCanceled(true);
        String command = parse.getReader().getString();
        RUNNING.set(true);
        try {
            source.getServer().getCommands().performPrefixedCommand(source.withPermission(2), command);
        } finally {
            RUNNING.set(false);
        }
    }

    private static void patch(CommandNode<CommandSourceStack> node) {
        Predicate<CommandSourceStack> current = node.getRequirement();
        if (current instanceof PlayerOrOriginal) {
            return;
        }
        try {
            REQUIREMENT.set(node, new PlayerOrOriginal(current));
            LOGGER.info("[ForgeTeleportOnly] Enabled /{} for players without OP", node.getName());
        } catch (IllegalAccessException | RuntimeException e) {
            LOGGER.error("[ForgeTeleportOnly] Failed to patch /{}", node.getName(), e);
        }
    }
}
