package com.crunkazcanbe.arcaneauras;

import com.crunkazcanbe.arcaneauras.client.AuraEvents;
import com.crunkazcanbe.arcaneauras.client.StyleRegistry;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;

/** Client-only visuals mod: servers never need it, so it is safe on any server. */
@Mod(modid = ArcaneAuras.MODID, name = "Arcane Auras", version = "0.1.0", clientSideOnly = true,
        acceptableRemoteVersions = "*")
public class ArcaneAuras {
    public static final String MODID = "arcaneauras";
    public static final Logger LOG = LogManager.getLogger("Arcane Auras");
    public static File configDir;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        configDir = new File(e.getModConfigurationDirectory(), MODID);
        configDir.mkdirs();
        MinecraftForge.EVENT_BUS.register(new AuraEvents());
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent e) {
        StyleRegistry.reload();
        ClientCommandHandler.instance.registerCommand(new com.crunkazcanbe.arcaneauras.client.AuraCommand());
    }
}
