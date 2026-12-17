package com.crunkazcanbe.arcaneauras.client;

import com.crunkazcanbe.arcaneauras.ArcaneAuras;
import com.crunkazcanbe.arcaneauras.ArcaneConfig;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraftforge.common.config.Config;
import net.minecraftforge.common.config.ConfigManager;
import java.lang.reflect.Field;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

/**
 * Client command: /arcaneauras reload (re-reads config/arcaneauras/enchantments.json),
 * /arcaneauras set <option> <value> (changes any config option live and saves it).
 */
public class AuraCommand extends CommandBase {
    @Override public String getName() { return "arcaneauras"; }
    @Override public String getUsage(ICommandSender sender) { return "/arcaneauras reload | /arcaneauras set <option> <value>"; }
    @Override public int getRequiredPermissionLevel() { return 0; }
    @Override public boolean checkPermission(MinecraftServer server, ICommandSender sender) { return true; }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 3 && args[0].equals("set")) {
            try {
                Field f = ArcaneConfig.class.getField(args[1]);
                if (f.getType() == boolean.class) f.setBoolean(null, Boolean.parseBoolean(args[2]));
                else if (f.getType() == int.class) f.setInt(null, Integer.parseInt(args[2]));
                else if (f.getType() == double.class) f.setDouble(null, Double.parseDouble(args[2]));
                else throw new CommandException("unsupported option type");
            } catch (NoSuchFieldException | IllegalAccessException | NumberFormatException e) {
                throw new CommandException("Unknown option or bad value: " + args[1] + " " + args[2]);
            }
            ConfigManager.sync(ArcaneAuras.MODID, Config.Type.INSTANCE);
            StyleRegistry.reload();
            sender.sendMessage(new TextComponentString("Arcane Auras: " + args[1] + " = " + args[2]));
            return;
        }
        StyleRegistry.reload();
        sender.sendMessage(new TextComponentString("Arcane Auras: reloaded " + ArcaneAuras.configDir.getName() + "/enchantments.json (see enchantments_detected.txt)"));
    }
}
