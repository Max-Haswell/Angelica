package com.gtnewhorizons.angelica.config;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import cpw.mods.fml.client.config.GuiConfig;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.StatCollector;

public class AngelicaGuiConfig extends GuiConfig {

    public AngelicaGuiConfig(GuiScreen parent) throws ConfigException {
        super(
                parent,
                ConfigurationManager.getConfigElementsMulti(
                        true,
                        AngelicaConfig.class,
                        CompatConfig.class,
                        FontConfig.class),
                "angelica",
                false,
                false,
                StatCollector.translateToLocal("angelica.configgui.title"));
    }
}
