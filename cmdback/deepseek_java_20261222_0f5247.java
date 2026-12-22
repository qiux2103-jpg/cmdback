package com.example.cmdback;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CommandSlotsData extends SavedData {
    private final Map<UUID, String[]> slots = new HashMap<>();
    private boolean breakBlocks = false;
    private boolean loopEnabled = false;
    private int awakenCooldownSeconds = 300;

    public String get(UUID uuid, int slot) {
        if (slot < 0 || slot > 2) {
            return "";
        }
        String[] arr = slots.get(uuid);
        if (arr == null) {
            return "";
        }
        return arr[slot] == null ? "" : arr[slot];
    }

    public void set(UUID uuid, int slot, String command) {
        if (slot < 0 || slot > 2) {
            return;
        }
        String[] arr = slots.computeIfAbsent(uuid, k -> new String[]{"", "", ""});
        arr[slot] = command;
        setDirty();
    }

    public boolean isBreakBlocks() {
        return breakBlocks;
    }

    public void setBreakBlocks(boolean breakBlocks) {
        this.breakBlocks = breakBlocks;
        setDirty();
    }

    public boolean isLoopEnabled() {
        return loopEnabled;
    }

    public void setLoopEnabled(boolean loopEnabled) {
        this.loopEnabled = loopEnabled;
        setDirty();
    }

    public int getAwakenCooldownSeconds() {
        return awakenCooldownSeconds;
    }

    public void setAwakenCooldownSeconds(int seconds) {
        this.awakenCooldownSeconds = Math.max(10, seconds);
        setDirty();
    }

    public static CommandSlotsData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
            new SavedData.Factory<>(CommandSlotsData::new, CommandSlotsData::load, null),
            "cmdback_slots"
        );
    }

    public static CommandSlotsData load(CompoundTag tag, HolderLookup.Provider registries) {
        CommandSlotsData data = new CommandSlotsData();
        data.breakBlocks = tag.getBoolean("breakBlocks");
        data.loopEnabled = tag.getBoolean("loopEnabled");
        data.awakenCooldownSeconds = tag.contains("awakenCooldownSeconds")
            ? Math.max(10, tag.getInt("awakenCooldownSeconds"))
            : 300;

        CompoundTag players = tag.getCompound("players");
        for (String key : players.getAllKeys()) {
            CompoundTag p = players.getCompound(key);
            data.slots.put(UUID.fromString(key), new String[]{
                p.getString("0"),
                p.getString("1"),
                p.getString("2")
            });
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("breakBlocks", breakBlocks);
        tag.putBoolean("loopEnabled", loopEnabled);
        tag.putInt("awakenCooldownSeconds", awakenCooldownSeconds);

        CompoundTag players = new CompoundTag();
        slots.forEach((uuid, arr) -> {
            CompoundTag p = new CompoundTag();
            p.putString("0", arr[0]);
            p.putString("1", arr[1]);
            p.putString("2", arr[2]);
            players.put(uuid.toString(), p);
        });
        tag.put("players", players);
        return tag;
    }
}