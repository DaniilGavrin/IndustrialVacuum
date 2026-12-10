package ru.bytewizard.industrialvacuum;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.Map;
import java.util.WeakHashMap;

/** Optional player-local visualization of real scanner results.
 * Disabled by default; no debug packet traffic when nobody subscribes.
 * Normal suction rendering is independent of this diagnostic overlay.
 */
final class VacuumDebug {
    enum Kind { EMPTY, BLOCK, ITEM }
    private static final Map<ServerPlayer,Boolean> viewers=new WeakHashMap<>();
    private static void setEnabled(ServerPlayer player,boolean enabled){
        if(enabled)viewers.put(player,Boolean.TRUE);
        else {viewers.remove(player);PacketDistributor.sendToPlayer(player,VisualFrame.clearDebug());}
    }
    static void register(RegisterCommandsEvent event){
        event.getDispatcher().register(Commands.literal("industrialvacuum")
            .requires(source->source.hasPermission(2))
            .then(Commands.literal("debug")
                .then(Commands.literal("rays")
                    .then(Commands.literal("on").executes(c->set(c.getSource(),true)))
                    .then(Commands.literal("off").executes(c->set(c.getSource(),false)))
                    .then(Commands.literal("status").executes(c->status(c.getSource()))))
                .then(AreaDebug.command())));
    }
    static boolean enabledFor(ServerPlayer player){return viewers.containsKey(player);}
    static void toggleFor(ServerPlayer player){
        if(!player.hasPermissions(2))return;
        setEnabled(player,!enabledFor(player));
    }
    private static int set(CommandSourceStack source,boolean enable) throws CommandSyntaxException {
        ServerPlayer player=source.getPlayerOrException();
        setEnabled(player,enable);
        source.sendSuccess(()->Component.translatable(enable?
            "message.industrialvacuum.debug.on":"message.industrialvacuum.debug.off"),false);
        return 1;
    }
    private static int status(CommandSourceStack source) throws CommandSyntaxException {
        boolean enabled=viewers.containsKey(source.getPlayerOrException());
        source.sendSuccess(()->Component.translatable(enabled?
            "message.industrialvacuum.debug.on":"message.industrialvacuum.debug.off"),false);
        return 1;
    }
    private VacuumDebug(){}
}
