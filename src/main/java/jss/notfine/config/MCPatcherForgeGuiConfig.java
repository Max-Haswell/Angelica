package jss.notfine.config;

import com.gtnewhorizon.gtnhlib.config.ConfigException;
import com.gtnewhorizon.gtnhlib.config.ConfigurationManager;

import cpw.mods.fml.client.config.GuiConfig;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.StatCollector;

public class MCPatcherForgeGuiConfig extends GuiConfig {

    public MCPatcherForgeGuiConfig(GuiScreen parent) throws ConfigException {
        super(
                parent,
                ConfigurationManager.getConfigElementsMulti(
                        true,
                        MCPatcherForgeConfig.CustomColors.class,
                        MCPatcherForgeConfig.CustomItemTextures.class,
                        MCPatcherForgeConfig.ConnectedTextures.class,
                        MCPatcherForgeConfig.ExtendedHD.class,
                        MCPatcherForgeConfig.RandomMobs.class,
                        MCPatcherForgeConfig.BetterSkies.class),
                "mcpatcherforge",
                false,
                false,
                StatCollector.translateToLocal("mcpatcherforge.gui.title"));
    }
}
