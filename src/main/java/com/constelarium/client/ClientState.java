package com.constelarium.client;

import com.constelarium.net.Net;
import net.minecraft.client.Minecraft;

public class ClientState {
    static Net.Sync data;
    static int[] cooldowns = new int[0];

    public static void accept(Net.Sync s) {
        data = s;
        cooldowns = s.cooldowns().clone();
        if (s.open()) Minecraft.getInstance().setScreen(new GrimoireScreen());
    }

    static void tick() {
        for (int i = 0; i < cooldowns.length; i++) if (cooldowns[i] > 0) cooldowns[i]--;
    }
}
