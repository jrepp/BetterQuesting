package betterquesting.fabric;

import betterquesting.api.properties.NativeProps;
import betterquesting.commands.AdminCommands;
import betterquesting.handlers.SaveLoadHandler;
import betterquesting.network.handlers.NetSettingSync;
import betterquesting.storage.QuestSettings;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.network.chat.Component;

import java.util.UUID;
import java.util.function.BiFunction;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** /bq_admin and /bq_user with the original names and permission levels. */
final class BQCommands
{
    private static final DynamicCommandExceptionType FAILED = new DynamicCommandExceptionType((what) -> Component.literal(what.toString()));

    private interface Action
    {
        boolean run(CommandContext<CommandSourceStack> context) throws CommandSyntaxException;
    }

    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T runs(T node, Action action)
    {
        return node.executes((context) -> {
            if(!SaveLoadHandler.INSTANCE.isLoaded() || !action.run(context)) throw FAILED.create("Nothing was done");
            return 1;
        });
    }

    private static AdminCommands.Reply reply(CommandContext<CommandSourceStack> context)
    {
        return (key, args) -> context.getSource().sendSuccess(() -> Messages.of(key, args), true);
    }

    private static UUID player(CommandContext<CommandSourceStack> context, String name) throws CommandSyntaxException
    {
        if(name.startsWith("@"))
        {
            return new EntitySelectorParser(new StringReader(name)).parse().findSinglePlayer(context.getSource()).getUUID();
        }

        UUID uuid = AdminCommands.findPlayerID(name);
        if(uuid == null) throw FAILED.create("Unknown player " + name);
        return uuid;
    }

    private static int questID(CommandContext<CommandSourceStack> context)
    {
        return IntegerArgumentType.getInteger(context, "quest_id");
    }

    /** "all" and a quest id, each with an optional player. */
    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T quests(T node, boolean withPlayer, BiFunction<CommandContext<CommandSourceStack>, Integer, Action> action)
    {
        var all = runs(literal("all"), (c) -> action.apply(c, null).run(c));
        var one = runs(argument("quest_id", IntegerArgumentType.integer(0)), (c) -> action.apply(c, questID(c)).run(c));

        if(withPlayer)
        {
            all.then(runs(argument("player", StringArgumentType.greedyString()), (c) -> action.apply(c, null).run(c)));
            one.then(runs(argument("player", StringArgumentType.greedyString()), (c) -> action.apply(c, questID(c)).run(c)));
        }

        return node.then(all).then(one);
    }

    private static UUID optionalPlayer(CommandContext<CommandSourceStack> context) throws CommandSyntaxException
    {
        try
        {
            return player(context, StringArgumentType.getString(context, "player"));
        } catch(IllegalArgumentException e) // No player argument
        {
            return null;
        }
    }

    static void register(CommandDispatcher<CommandSourceStack> dispatcher)
    {
        var admin = literal("bq_admin").requires((source) -> source.hasPermission(2));

        var complete = argument("quest_id", IntegerArgumentType.integer(0));
        runs(complete, (c) -> AdminCommands.complete(reply(c), questID(c), c.getSource().getPlayerOrException().getUUID()));
        complete.then(runs(argument("player", StringArgumentType.greedyString()),
                (c) -> AdminCommands.complete(reply(c), questID(c), player(c, StringArgumentType.getString(c, "player")))));
        admin.then(literal("complete").then(complete));

        admin.then(quests(literal("reset"), true, (context, id) -> (c) -> AdminCommands.reset(reply(c), id, optionalPlayer(c))));
        admin.then(quests(literal("delete"), false, (context, id) -> (c) -> AdminCommands.delete(reply(c), id)));

        admin.then(runs(literal("edit"), (c) -> { AdminCommands.edit(reply(c), null); return true; })
                .then(runs(argument("value", StringArgumentType.word()), (c) -> { AdminCommands.edit(reply(c), flag(c)); return true; })));
        admin.then(runs(literal("hardcore"), (c) -> { AdminCommands.hardcore(reply(c), null); return true; })
                .then(runs(argument("value", StringArgumentType.word()), (c) -> { AdminCommands.hardcore(reply(c), flag(c)); return true; })));

        var lives = literal("lives");

        for(String action : new String[]{"add", "set", "max", "default"})
        {
            var value = argument("value", IntegerArgumentType.integer());
            runs(value, (c) -> AdminCommands.lives(reply(c), action, IntegerArgumentType.getInteger(c, "value"), null));

            if(action.equals("add") || action.equals("set"))
            {
                value.then(runs(argument("player", StringArgumentType.greedyString()), (c) -> AdminCommands.lives(reply(c), action,
                        IntegerArgumentType.getInteger(c, "value"), player(c, StringArgumentType.getString(c, "player")))));
            }

            lives.then(literal(action).then(value));
        }

        admin.then(lives);

        admin.then(literal("default")
                .then(runs(literal("save"), (c) -> AdminCommands.defaultSave(reply(c), null))
                        .then(runs(argument("file_name", StringArgumentType.greedyString()), (c) -> AdminCommands.defaultSave(reply(c), StringArgumentType.getString(c, "file_name")))))
                .then(runs(literal("load"), (c) -> AdminCommands.defaultLoad(reply(c), null))
                        .then(runs(argument("file_name", StringArgumentType.greedyString()), (c) -> AdminCommands.defaultLoad(reply(c), StringArgumentType.getString(c, "file_name")))))
                .then(literal("set")
                        .then(runs(argument("file_name", StringArgumentType.greedyString()), (c) -> AdminCommands.defaultSet(reply(c), StringArgumentType.getString(c, "file_name"))))));

        admin.then(runs(literal("purge_hidden_quests"), (c) -> { AdminCommands.purgeHiddenQuests(reply(c)); return true; }));
        dispatcher.register(admin);

        dispatcher.register(literal("bq_user")
                .then(runs(literal("help"), (c) -> { reply(c).send("betterquesting.refuse.guide_book"); return true; }))
                .then(runs(literal("refresh"), (c) -> {
                    AdminCommands.refresh(reply(c), ServerBridge.get().wrap(c.getSource().getPlayerOrException()));
                    return true;
                }))
                .then(runs(literal("hardcore"), (c) -> {
                    var server = c.getSource().getServer();
                    var player = c.getSource().getPlayerOrException();
                    if(!server.isSingleplayer() || !server.isSingleplayerOwner(player.getGameProfile())) return false;
                    QuestSettings.INSTANCE.setProperty(NativeProps.HARDCORE, true);
                    SaveLoadHandler.INSTANCE.markDirty();
                    reply(c).send("betterquesting.cmd.hardcore", "on");
                    NetSettingSync.sendSync(null);
                    return true;
                })));
    }

    private static boolean flag(CommandContext<CommandSourceStack> context)
    {
        String value = StringArgumentType.getString(context, "value");
        return value.equalsIgnoreCase("on") || Boolean.parseBoolean(value);
    }
}
