package com.moddedmite.autobackup.thread;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import com.moddedmite.autobackup.ABCConfig;
import com.moddedmite.autobackup.AutoBackupClient;
import net.minecraft.ChatMessageComponent;
import net.minecraft.EnumChatFormatting;
import net.minecraft.Minecraft;

public class BackupThread extends Thread {
    private static BackupThread INSTANCE;
    protected final Minecraft client;
    protected File worldFile;
    protected final File backupFolder;
    protected static final DateFormat format = new SimpleDateFormat("yyyy-MM-dd_hh-mm-ss");

    public BackupThread(File worldFile, Minecraft client) {
        setName("World Backup Thread");
        this.worldFile = worldFile;
        this.client = client;
        this.backupFolder = new File(Minecraft.getMinecraft().saves_dir_MITE.getParent(), "backup");
    }

    private static void compress(File sourceFile, ZipOutputStream zos, String name, boolean KeepDirStructure) throws Exception {
        byte[] buf = new byte[1024];
        if (sourceFile.isFile()) {
            zos.putNextEntry(new ZipEntry(name));
            FileInputStream in = new FileInputStream(sourceFile);
            while (true) {
                int len = in.read(buf);
                if (len != -1) {
                    zos.write(buf, 0, len);
                } else {
                    zos.closeEntry();
                    in.close();
                    return;
                }
            }
        } else {
            File[] listFiles = sourceFile.listFiles();
            if (listFiles == null || listFiles.length == 0) {
                if (KeepDirStructure) {
                    zos.putNextEntry(new ZipEntry(name + "/"));
                    zos.closeEntry();
                    return;
                }
                return;
            }
            for (File file : listFiles) {
                if (KeepDirStructure) {
                    compress(file, zos, name + "/" + file.getName(), KeepDirStructure);
                } else {
                    compress(file, zos, file.getName(), KeepDirStructure);
                }
            }
        }
    }

    public static void setWorldDir(File dir, Minecraft client) {
        if (INSTANCE == null) {
            INSTANCE = new BackupThread(dir, client);
            INSTANCE.start();
        } else {
            INSTANCE.setWorldFile(dir);
        }
    }

    public static void toZip(File srcDir, OutputStream out, boolean KeepDirStructure) throws RuntimeException {
        ZipOutputStream zos = null;
        try {
            try {
                ZipOutputStream zos2 = new ZipOutputStream(out);
                compress(srcDir, zos2, srcDir.getName(), KeepDirStructure);
                if (zos2 != null) {
                    try {
                        zos2.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            } catch (Exception e2) {
                throw new RuntimeException("zip error from ZipUtils", e2);
            }
        } catch (Throwable th) {
            if (zos != null) {
                try {
                    zos.close();
                } catch (IOException e3) {
                    e3.printStackTrace();
                }
            }
            throw th;
        }
    }

    @Override
    public void run() {
        while (true) {
            try {
                File datsBackupDir = createBackupDirectory("world");
                sendChatMsgToAllPlayers(ChatMessageComponent.createFromTranslationKey("autobackup.backup_world_before_start.name").setColor(EnumChatFormatting.DARK_PURPLE));
                Thread.sleep(10000L);
                sendChatMsgToAllPlayers(ChatMessageComponent.createFromTranslationKey("autobackup.backup_world_start.name").setColor(EnumChatFormatting.DARK_GREEN));
                long start = System.currentTimeMillis();
                toZip(this.worldFile, new FileOutputStream(new File(datsBackupDir, this.worldFile.getName() + "_" + format.format(new Date()) + ".zip")), true);
                long end = System.currentTimeMillis();
                long took = end - start;
                AutoBackupClient.LOGGER.info("The world {} compressed backup completes, time-consuming:{} ms", this.worldFile.getName(), took);
                sendChatMsgToAllPlayers(ChatMessageComponent.createFromTranslationWithSubstitutions("autobackup.backup_world_success.name", took));
                cleanupOldBackups(datsBackupDir, this.worldFile.getName() + "_.*\\.zip", ABCConfig.MaxBackupCount.getIntegerValue());
                Thread.sleep(Math.max(ABCConfig.BackupDelay.getIntegerValue() * 1000L - 10000L, 100000L));
            } catch (FileNotFoundException | InterruptedException | NullPointerException e) {
                AutoBackupClient.LOGGER.error("An error occurred during world files backup: ", e);
                break;
            }
        }
    }

    protected void cleanupOldBackups(File backupDir, String filePattern, int maxBackups) {
        try {
            File[] files = backupDir.listFiles((dir, name) -> name.matches(filePattern));
            if (files == null || files.length == 0) return;
            if (files.length <= maxBackups) return;
            Arrays.sort(files, Comparator.comparingLong(File::lastModified));
            int filesToDelete = files.length - maxBackups;
            for (int i = 0; i < filesToDelete; i++) {
                if (files[i].delete()) {
                    AutoBackupClient.LOGGER.info("The old backup file has been deleted: {}", files[i].getName());
                } else {
                    AutoBackupClient.LOGGER.warn("Unable to delete old backup files: {}", files[i].getName());
                }
            }
        } catch (Exception e) {
            AutoBackupClient.LOGGER.error("Error cleaning up old backup files: ", e);
        }
    }

    protected File createBackupDirectory(String subDirName) {
        if (!backupFolder.exists()) {
            backupFolder.mkdir();
        }
        File worldBackupDir = new File(backupFolder, this.worldFile.getName());
        if (!worldBackupDir.exists()) {
            worldBackupDir.mkdirs();
        }
        File subBackupDir = new File(worldBackupDir, subDirName);
        if (!subBackupDir.exists()) {
            subBackupDir.mkdirs();
        }
        return subBackupDir;
    }

    protected void sendChatMsgToAllPlayers(ChatMessageComponent msg) {
        if (this.client.thePlayer != null) this.client.thePlayer.sendChatToPlayer(ChatMessageComponent.createFromText("[Client] ").appendComponent(msg));
    }

    protected void setWorldFile(File file) {
        this.worldFile = file;
    }
}