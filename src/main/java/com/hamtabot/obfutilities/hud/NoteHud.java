package com.hamtabot.obfutilities.hud;

import com.hamtabot.obfutilities.OBFUtilities;
import com.hamtabot.obfutilities.config.ModConfig;
import com.hamtabot.obfutilities.ui.Draw;
import com.hamtabot.obfutilities.ui.HudElement;
import com.hamtabot.obfutilities.ui.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** A card showing the note the player wrote in the config, such as the items still missing for an event. */
public final class NoteHud implements HudElement {

    public static final NoteHud INSTANCE = new NoteHud();

    private static final int PAD = 6, LINE = 10, MIN_W = 70, MAX_TEXT_W = 160;
    private static final int DEFAULT_X = 10, DEFAULT_Y = 120;
    private static final String TITLE = "Notes", EMPTY = "Note vide";

    // the text is only wrapped again when the note changes
    private String wrappedFor;
    private final List<OrderedText> lines = new ArrayList<>();
    private int textW;

    private NoteHud() {}

    /** An empty note stays off the screen, but can still be placed from the HUD editor. */
    @Override
    public boolean isShown() { return OBFUtilities.config.noteHudEnabled; }

    @Override public float scale() { return OBFUtilities.config.noteHudScale; }

    @Override public void setScale(float s) { OBFUtilities.config.noteHudScale = HudElement.clampScale(s); }

    @Override
    public void setPos(int x, int y) {
        int[] b = bounds();
        OBFUtilities.config.noteHudPos.set(x, y, b[2], b[3]);
    }

    @Override
    public void resetPos() {
        setScale(1f);
        setPos(DEFAULT_X, DEFAULT_Y);
    }

    private int[] size() {
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        String note = OBFUtilities.config.noteText;
        if (!note.equals(wrappedFor)) {
            wrappedFor = note;
            lines.clear();
            String shown = note.isBlank() ? EMPTY : note.stripTrailing();
            textW = Math.max(MIN_W, tr.getWidth(TITLE));
            for (String paragraph : shown.split("\n", -1)) {
                // wrapping an empty string gives no line at all, and blank lines are part of the note
                if (paragraph.isEmpty()) lines.add(OrderedText.EMPTY);
                else lines.addAll(tr.wrapLines(Text.literal(paragraph), MAX_TEXT_W));
            }
            for (OrderedText line : lines) textW = Math.max(textW, tr.getWidth(line));
        }
        return new int[]{ PAD * 2 + textW, PAD * 2 + LINE * (lines.size() + 1) + 2 };
    }

    public void render(DrawContext ctx, boolean editing) {
        MinecraftClient client = MinecraftClient.getInstance();
        ModConfig cfg = OBFUtilities.config;
        if (client.player == null || !isShown() || (!editing && cfg.noteText.isBlank())) return;
        TextRenderer tr = client.textRenderer;
        int[] sz = size();
        int[] b = bounds(sz);
        float scale = scale();

        ctx.getMatrices().push();
        ctx.getMatrices().translate(b[0], b[1], 0);
        ctx.getMatrices().scale(scale, scale, 1f);
        ctx.draw(() -> {
            Draw.overlayCard(ctx, 0, 0, sz[0], sz[1], editing);
            ctx.drawText(tr, TITLE, PAD, PAD, Theme.ACCENT, false);
            Draw.fill(ctx, PAD, PAD + LINE, sz[0] - PAD, PAD + LINE + 1, Theme.DIVIDER);
            int y = PAD + LINE + 3;
            for (OrderedText line : lines) {
                ctx.drawText(tr, line, PAD, y, Theme.TEXT, false);
                y += LINE;
            }
        });
        ctx.getMatrices().pop();

        if (editing) Draw.resizeGrip(ctx, b[0] + b[2], b[1] + b[3]);
    }

    @Override
    public int[] bounds() { return bounds(size()); }

    private int[] bounds(int[] sz) {
        float scale = scale();
        int w = Math.round(sz[0] * scale), h = Math.round(sz[1] * scale);
        int[] p = OBFUtilities.config.noteHudPos.resolve(w, h, DEFAULT_X, DEFAULT_Y);
        return new int[]{ p[0], p[1], w, h };
    }
}
