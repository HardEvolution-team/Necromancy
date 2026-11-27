package com.electrifiedded.necromancy.client.gui;

import com.electrifiedded.necromancy.lib.ConfigurationNecromancy;
import com.electrifiedded.necromancy.lib.ReferenceNecromancy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.common.config.ConfigElement;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.client.IModGuiFactory;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.IConfigElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class NecroGuiFactory implements IModGuiFactory {
    @Override public void initialize(Minecraft mc) {}
    @Override public boolean hasConfigGui() { return true; }
    @Override public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() { return null; }

    @Override
    public GuiScreen createConfigGui(GuiScreen parent) {
        Configuration c = ConfigurationNecromancy.config;
        List<IConfigElement> list = new ArrayList<>();
        for (String name : c.getCategoryNames()) {
            if (name.contains(".")) continue;
            list.add(new ConfigElement(c.getCategory(name)));
        }
        return new GuiConfig(parent, list, ReferenceNecromancy.MOD_ID, false, false, ReferenceNecromancy.MOD_NAME);
    }
}
