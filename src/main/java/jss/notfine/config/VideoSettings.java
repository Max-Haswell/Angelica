package jss.notfine.config;

import cpw.mods.fml.client.FMLClientHandler;
import jss.notfine.NotFine;
import jss.notfine.core.Settings;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.Set;

public class VideoSettings {
    private final File optionsFile;

    public VideoSettings(File optionsFile) {
        this.optionsFile = optionsFile;
    }

    public void loadSettings() {
        try {
            if (!optionsFile.exists() && !optionsFile.createNewFile()) {
                return;
            }
            Set<Settings> loadedSettings = EnumSet.noneOf(Settings.class);
            try (BufferedReader bufferedreader = new BufferedReader(
                new InputStreamReader(new FileInputStream(optionsFile), StandardCharsets.UTF_8))) {
                String settingString;
                while ((settingString = bufferedreader.readLine()) != null) {
                    try {
                        String[] fragments = settingString.split(":", 2);
                        Settings setting = Settings.valueOf(fragments[0]);
                        setting.option.deserialize(fragments[1]);
                        setting.applyChanges();
                        loadedSettings.add(setting);
                    } catch (Exception exception) {
                        NotFine.logger.warn("Skipping bad option: " + settingString);
                    }
                }
            }

            for (Settings setting : Settings.values()) {
                if (!loadedSettings.contains(setting)) {
                    setting.applyChanges();
                }
            }
        } catch (Exception exception) {
            NotFine.logger.error("Failed to load options", exception);
        }
    }

    public void saveSettings() {
        if (FMLClientHandler.instance().isLoading()) return;
        try (BufferedWriter writer = new BufferedWriter(
            new OutputStreamWriter(new FileOutputStream(optionsFile), StandardCharsets.UTF_8))) {
            for (Settings setting : Settings.values()) {
                writer.write(setting.name() + ':' + setting.option.getStore());
                writer.newLine();
            }
        } catch (Exception exception) {
            NotFine.logger.error("Failed to save options", exception);
        }
    }

}
