package com.mo3z;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/** Menu drawn by the mod itself so that it can use the chosen color. */
public class MenuScreen extends Screen {
    private static final int WIDTH = 180;
    private static final int ROW = 20;

    private record Entry(Supplier<String> label, Supplier<Boolean> on, IntConsumer click) {}

    private final List<Entry> entries = new ArrayList<>();

    public MenuScreen() {
        super(Text.literal("mo3z client"));
        toggle("Info HUD", () -> Config.hud, () -> Config.hud = !Config.hud);
        toggle("CPS", () -> Config.cps, () -> Config.cps = !Config.cps);
        toggle("Keystrokes", () -> Config.keystrokes, () -> Config.keystrokes = !Config.keystrokes);
        toggle("Armor", () -> Config.armor, () -> Config.armor = !Config.armor);
        toggle("Low Fire", () -> Config.lowFire, () -> Config.lowFire = !Config.lowFire);
        toggle("Fullbright", () -> Config.fullbright, () -> Config.fullbright = !Config.fullbright);
        toggle("Toggle Sprint", () -> Config.toggleSprint, () -> Config.toggleSprint = !Config.toggleSprint);
        // left click: next color, right click: previous color
        entries.add(new Entry(() -> "Color: < " + Config.theme.label + " >", () -> true,
                direction -> Config.theme = Config.theme.step(direction)));
    }

    private void toggle(String name, Supplier<Boolean> state, Runnable flip) {
        entries.add(new Entry(() -> name + ": " + (state.get() ? "ON" : "OFF"), state, direction -> flip.run()));
    }

    private int left() {
        return width / 2 - WIDTH / 2;
    }

    private int top() {
        return height / 2 - (entries.size() * ROW + 24) / 2;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int x = left();
        int y = top();
        int accent = Config.theme.color;

        context.fill(x - 4, y - 4, x + WIDTH + 4, y + 24 + entries.size() * ROW + 2, 0xC0101018);
        context.fill(x - 4, y - 4, x + WIDTH + 4, y - 2, accent);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, y + 5, accent);

        y += 24;
        for (Entry entry : entries) {
            boolean hover = inside(mouseX, mouseY, x, y);
            context.fill(x, y, x + WIDTH, y + ROW - 2, hover ? 0x60FFFFFF : 0x40000000);
            if (entry.on().get()) {
                context.fill(x, y, x + 3, y + ROW - 2, accent);
            }
            context.drawCenteredTextWithShadow(textRenderer, entry.label().get(), width / 2, y + 5,
                    entry.on().get() ? accent : 0xFF999999);
            y += ROW;
        }
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int y = top() + 24;
        for (Entry entry : entries) {
            if (inside(click.x(), click.y(), left(), y)) {
                entry.click().accept(click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT ? -1 : 1);
                Config.save();
                return true;
            }
            y += ROW;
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

    private boolean inside(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + WIDTH && mouseY >= y && mouseY < y + ROW - 2;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
