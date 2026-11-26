package com.mo3z;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.BooleanSupplier;

/** Dark menu with a category sidebar on the left and module switches on the right. */
public class MenuScreen extends Screen {
    private static final int SIDEBAR = 90;
    private static final int ROW = 32;
    private static final int TAB = 22;
    private static final int PANEL = 0xF0101613;
    private static final int SIDE = 0xF00B100E;
    private static final int CARD = 0xFF18201C;
    private static final int CARD_HOVER = 0xFF202B25;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFF8A958F;

    private record Module(String name, String info, BooleanSupplier on, Runnable flip) {}

    private record Category(String name, List<Module> modules) {}

    private static final List<Category> CATEGORIES = List.of(
            new Category("Combat", List.of(
                    new Module("CPS", "Clicks per second",
                            () -> Config.cps, () -> Config.cps = !Config.cps),
                    new Module("Keystrokes", "Shows pressed keys",
                            () -> Config.keystrokes, () -> Config.keystrokes = !Config.keystrokes),
                    new Module("Combat Hitboxes", "Red hitbox on your target",
                            () -> Config.combatHitbox, () -> Config.combatHitbox = !Config.combatHitbox))),
            new Category("Visual", List.of(
                    new Module("Info HUD", "FPS and position",
                            () -> Config.hud, () -> Config.hud = !Config.hud),
                    new Module("Armor", "Worn armor, bottom left",
                            () -> Config.armor, () -> Config.armor = !Config.armor),
                    new Module("Low Fire", "Lower fire overlay",
                            () -> Config.lowFire, () -> Config.lowFire = !Config.lowFire),
                    new Module("Fullbright", "See in the dark",
                            () -> Config.fullbright, () -> Config.fullbright = !Config.fullbright))),
            new Category("Movement", List.of(
                    new Module("Toggle Sprint", "Sprint while walking forward",
                            () -> Config.toggleSprint, () -> Config.toggleSprint = !Config.toggleSprint))),
            new Category("Theme", List.of()));

    private static int selected = 0; // remembered while the game is running

    public MenuScreen() {
        super(Text.literal("mo3z client"));
    }

    private int panelWidth() {
        return Math.min(360, width - 10);
    }

    private int panelHeight() {
        return Math.min(180, height - 10);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int top() {
        return (height - panelHeight()) / 2;
    }

    private int contentX() {
        return left() + SIDEBAR + 8;
    }

    private int contentWidth() {
        return panelWidth() - SIDEBAR - 16;
    }

    private int rowY(int index) {
        return top() + 30 + index * (ROW + 4);
    }

    private int tabY(int index) {
        return top() + 32 + index * (TAB + 2);
    }

    // theme colors are shown in two columns
    private int colorX(int index) {
        return contentX() + (index % 2) * (contentWidth() / 2 + 2);
    }

    private int colorY(int index) {
        return top() + 30 + (index / 2) * 26;
    }

    private int colorWidth() {
        return contentWidth() / 2 - 2;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        int accent = Config.theme.color;

        context.fill(x, y, x + panelWidth(), y + panelHeight(), PANEL);
        context.fill(x, y, x + SIDEBAR, y + panelHeight(), SIDE);
        context.fill(x, y, x + panelWidth(), y + 2, accent);
        context.drawTextWithShadow(textRenderer, title, x + 10, y + 12, accent);

        for (int i = 0; i < CATEGORIES.size(); i++) {
            int ty = tabY(i);
            boolean active = i == selected;
            if (active || inside(mouseX, mouseY, x + 5, ty, SIDEBAR - 10, TAB)) {
                context.fill(x + 5, ty, x + SIDEBAR - 5, ty + TAB, active ? CARD_HOVER : CARD);
            }
            if (active) {
                context.fill(x + 5, ty, x + 7, ty + TAB, accent);
            }
            context.drawTextWithShadow(textRenderer, CATEGORIES.get(i).name(), x + 14, ty + 7,
                    active ? WHITE : GRAY);
        }

        Category category = CATEGORIES.get(selected);
        context.drawTextWithShadow(textRenderer, category.name() + " Modules", contentX(), y + 12, WHITE);

        if (category.modules().isEmpty()) {
            Theme[] themes = Theme.values();
            for (int i = 0; i < themes.length; i++) {
                int cx = colorX(i);
                int cy = colorY(i);
                boolean hover = inside(mouseX, mouseY, cx, cy, colorWidth(), 22);
                context.fill(cx, cy, cx + colorWidth(), cy + 22, hover ? CARD_HOVER : CARD);
                context.fill(cx + 5, cy + 5, cx + 17, cy + 17, themes[i].color);
                context.drawTextWithShadow(textRenderer, themes[i].label, cx + 24, cy + 7,
                        themes[i] == Config.theme ? themes[i].color : GRAY);
            }
            return;
        }

        for (int i = 0; i < category.modules().size(); i++) {
            Module module = category.modules().get(i);
            int rx = contentX();
            int ry = rowY(i);
            boolean on = module.on().getAsBoolean();
            boolean hover = inside(mouseX, mouseY, rx, ry, contentWidth(), ROW);

            context.fill(rx, ry, rx + contentWidth(), ry + ROW, hover ? CARD_HOVER : CARD);
            context.drawTextWithShadow(textRenderer, module.name(), rx + 8, ry + 6, WHITE);
            context.drawTextWithShadow(textRenderer,
                    textRenderer.trimToWidth(module.info(), contentWidth() - 44), rx + 8, ry + 19, GRAY);

            // switch
            int sx = rx + contentWidth() - 30;
            int sy = ry + 11;
            context.fill(sx, sy, sx + 22, sy + 10, on ? accent : 0xFF3A443F);
            int knob = on ? sx + 13 : sx + 1;
            context.fill(knob, sy + 1, knob + 8, sy + 9, on ? 0xFF101613 : WHITE);
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(click, doubled);

        for (int i = 0; i < CATEGORIES.size(); i++) {
            if (inside(click.x(), click.y(), left() + 5, tabY(i), SIDEBAR - 10, TAB)) {
                selected = i;
                return true;
            }
        }

        List<Module> modules = CATEGORIES.get(selected).modules();
        if (modules.isEmpty()) {
            Theme[] themes = Theme.values();
            for (int i = 0; i < themes.length; i++) {
                if (inside(click.x(), click.y(), colorX(i), colorY(i), colorWidth(), 22)) {
                    Config.theme = themes[i];
                    Config.save();
                    return true;
                }
            }
        }
        for (int i = 0; i < modules.size(); i++) {
            if (inside(click.x(), click.y(), contentX(), rowY(i), contentWidth(), ROW)) {
                modules.get(i).flip().run();
                Config.save();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (input.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
