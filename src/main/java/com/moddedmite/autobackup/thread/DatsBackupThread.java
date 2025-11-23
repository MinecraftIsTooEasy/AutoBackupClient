package com.moddedmite.autobackup.thread;

import com.moddedmite.autobackup.ABCConfig;
import com.moddedmite.autobackup.AutoBackupClient;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EnumChatFormatting;
import net.minecraft.Minecraft;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Date;

public class DatsBackupThread extends BackupThread {
    private static BackupThread INSTANCE;
    private File worldFile;

    public DatsBackupThread(File worldFile, Minecraft client) {
        super(worldFile, client);
        setName("Dats Backup Thread");
        this.worldFile = worldFile;
    }

    public static void setWorldDir(File dir, Minecraft client) {
        if (INSTANCE == null) {
            INSTANCE = new DatsBackupThread(dir, client);
            INSTANCE.start();
        } else {
            INSTANCE.setWorldFile(dir);
        }
    }

    @Override
    public void run() {
        while (true) {
            try {
                sendChatMsgToAllPlayers(ChatMessageComponent.createFromTranslationKey("autobackup.backup_dats_before_start.name").setColor(EnumChatFormatting.DARK_PURPLE));
                Thread.sleep(10000L);
                sendChatMsgToAllPlayers(ChatMessageComponent.createFromTranslationKey("autobackup.backup_dats_start.name").setColor(EnumChatFormatting.DARK_GREEN));
                File datsBackupDir = createBackupDirectory("dats");
                long start = System.currentTimeMillis();

                File tempDir = new File(datsBackupDir, "temp_" + System.currentTimeMillis());
                tempDir.mkdirs();
                this.copyLevelDat(tempDir, "level.dat");
                this.copyLevelDat(tempDir, "level.dat_mcr");
                this.copyLevelDat(tempDir, "level.dat_old");
                toZip(tempDir, new FileOutputStream(new File(datsBackupDir, "level_files_" + format.format(new Date()) + ".zip")), false);
                deleteDirectory(tempDir);

                File playersDir = new File(worldFile, "players");
                if (playersDir.exists() && playersDir.isDirectory()) {
                    toZip(playersDir, new FileOutputStream(new File(datsBackupDir, "players_" + format.format(new Date()) + ".zip")), true);
                }

                long end = System.currentTimeMillis();
                long took = end - start;
                AutoBackupClient.LOGGER.info("Level files and players folder backups are completed, which takes time:{} ms", took);
                sendChatMsgToAllPlayers(ChatMessageComponent.createFromTranslationWithSubstitutions("autobackup.backup_dats_success.name", took));
                cleanupOldBackups(datsBackupDir, "level_files_.*\\.zip", ABCConfig.MaxDatsBackupCount.getIntegerValue());
                cleanupOldBackups(datsBackupDir, "players_.*\\.zip", ABCConfig.MaxDatsBackupCount.getIntegerValue());
                Thread.sleep(Math.max(ABCConfig.DatsBackupDelay.getIntegerValue() * 1000L - 10000L, 100000L));

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                AutoBackupClient.LOGGER.error("An error occurred during dat files backup: ", e);
            }
        }
    }

    private void copyLevelDat(File tempDir, String fileName) throws IOException {
        File levelDatFile = new File(worldFile, fileName);
        if (levelDatFile.exists()) {
            File backupLevelDat = new File(tempDir, fileName);
            copyFile(levelDatFile, backupLevelDat);
        }
    }

    private void copyFile(File source, File dat) throws IOException {
        try (FileInputStream fis = new FileInputStream(source);
             FileOutputStream fos = new FileOutputStream(dat)) {
            byte[] buffer = new byte[1024];
            int length;
            while ((length = fis.read(buffer)) > 0) {
                fos.write(buffer, 0, length);
            }
        }
    }

    private void deleteDirectory(File dir) {
        if (dir.isDirectory()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File file : files) {
                    deleteDirectory(file);
                }
            }
            dir.delete();
        } else {
            dir.delete();
        }
    }
}
