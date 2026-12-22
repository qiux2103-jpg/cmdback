package com.example.cmdback;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(CmdBack.MODID)
public class CmdBack {
    public static final String MODID = "cmdback";

    public CmdBack() {
        NeoForge.EVENT_BUS.addListener(ModCommands::onRegisterCommands);
    }
}