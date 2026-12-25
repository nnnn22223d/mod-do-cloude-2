package com.constelarium.client;

import com.constelarium.Constelarium;
import com.constelarium.net.Net;
import com.constelarium.spell.Spell;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GrimoireScreen extends Screen {
    private static final int W = 260, ROW = 22, H = 36 + ROW * 8;

    GrimoireScreen() { super(Component.translatable("item.constelarium.grimoire")); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBackground(g);
        Net.Sync d = ClientState.data;
        if (d == null) return;
        int x = (width - W) / 2, y = (height - H) / 2;
        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, 0xFFFFD66E);
        g.fill(x, y, x + W, y + H, 0xF0141030);
        g.drawCenteredString(font, title, width / 2, y + 7, 0xFFD66E);
        g.drawCenteredString(font, Component.translatable("gui.constelarium.rank", d.rank(), d.xp()), width / 2, y + 19, 0x78E6FF);
        Spell hovered = null;
        for (Spell s : Spell.values()) {
            int ry = y + 34 + s.ordinal() * ROW;
            boolean known = (d.learned() & 1 << s.ordinal()) != 0;
            if (mx >= x + 4 && mx < x + W - 4 && my >= ry && my < ry + ROW - 2) hovered = s;
            g.fill(x + 4, ry, x + W - 4, ry + ROW - 2, hovered == s ? 0x50FFFFFF : d.selected() == s.ordinal() ? 0x40FFD66E : 0x20FFFFFF);
            g.blit(Constelarium.id("textures/spell/" + s.key() + ".png"), x + 7, ry + 2, 0, 0, 16, 16, 16, 16);
            g.drawString(font, s.title(), x + 28, ry + 6, known ? 0xFFFFFF : 0x6A6A80);
            g.drawString(font, s.cost + " ✦  " + s.cooldown / 20f + "s", x + W - 78, ry + 6, known ? 0x78E6FF : 0x55556A);
        }
        if (hovered != null) {
            boolean known = (d.learned() & 1 << hovered.ordinal()) != 0;
            Component hint = known ? Component.translatable("gui.constelarium.click")
                    : Component.translatable("gui.constelarium.locked", new net.minecraft.world.item.ItemStack(hovered.catalyst()).getHoverName(),
                    hovered.rank, hovered.levels);
            g.renderComponentTooltip(font, java.util.List.of(hovered.description(), hint), mx, my);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = (width - W) / 2, y = (height - H) / 2;
        int row = (int) Math.floor((my - y - 34) / ROW);
        if (button == 0 && mx >= x && mx < x + W && row >= 0 && row < Spell.values().length
                && ClientState.data != null && (ClientState.data.learned() & 1 << row) != 0) {
            Net.select(row);
            onClose();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean isPauseScreen() { return false; }
}
