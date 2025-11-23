package com.moddedmite.autobackup;

import com.moddedmite.autobackup.thread.BackupThread;
import com.moddedmite.autobackup.thread.DatsBackupThread;
import fi.dy.masa.malilib.config.ConfigManager;
import moddedmite.rustedironcore.api.event.Handlers;
import moddedmite.rustedironcore.api.event.events.PlayerLoggedInEvent;
import moddedmite.rustedironcore.api.event.listener.IPlayerEventListener;
import net.fabricmc.api.ClientModInitializer;

import net.minecraft.ISaveHandler;
import net.minecraft.Minecraft;
import net.minecraft.World;
import net.xiaoyu233.fml.ModResourceManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;

public class AutoBackupClient implements ClientModInitializer {
    public static final String MOD_ID = "autobuckupclient";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {
        ModResourceManager.addResourcePackDomain(MOD_ID);
        ABCConfig.getInstance().load();
        ConfigManager.getInstance().registerConfig(ABCConfig.getInstance());
        Handlers.PlayerEvent.register(new IPlayerEventListener() {
            @Override
            public void onPlayerLoggedIn(PlayerLoggedInEvent event) {
                Minecraft client = Minecraft.getMinecraft();
                World world = event.player().getWorld();
                ISaveHandler saveHandler = world.getSaveHandler();
                File worldFlies = new File(client.saves_dir_MITE, saveHandler.getWorldDirectoryName());
                if (ABCConfig.BackupWorld.getBooleanValue()) BackupThread.setWorldDir(worldFlies, client);
                if (ABCConfig.BackupDats.getBooleanValue()) DatsBackupThread.setWorldDir(worldFlies, client);
            }
        });
    }
}
