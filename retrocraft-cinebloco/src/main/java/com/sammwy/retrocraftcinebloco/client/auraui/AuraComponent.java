package com.sammwy.retrocraftcinebloco.client.auraui;

import dev.cinebloco.client.peraos.Mola;

import java.util.ArrayList;
import java.util.List;

/**
 * AuraComponent: Declarative interactive UI element.
 */
public abstract class AuraComponent<T extends AuraComponent<T>> {

    protected int x = 0;
    protected int y = 0;
    protected int width = 0;
    protected int height = 0;

    protected boolean visible = true;
    protected boolean hovered = false;
    protected boolean pressed = false;
    protected boolean enabled = true;

    // Physical spring for micro-interactions (press-scale 0.96x on click)
    protected final Mola scaleSpring = new Mola(0.2f, 0.85f, 1.0f);
    protected Runnable onClick = null;

    protected final List<AuraComponent<?>> children = new ArrayList<>();

    @SuppressWarnings("unchecked")
    protected T self() {
        return (T) this;
    }

    public T setPosition(int x, int y) {
        this.x = x;
        this.y = y;
        return self();
    }

    public T setSize(int width, int height) {
        this.width = width;
        this.height = height;
        return self();
    }

    public T setBounds(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        return self();
    }

    public T onClick(Runnable action) {
        this.onClick = action;
        return self();
    }

    public T addChild(AuraComponent<?> child) {
        if (child != null && !children.contains(child)) {
            children.add(child);
        }
        return self();
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public boolean isVisible() { return visible; }
    public T setVisible(boolean visible) { this.visible = visible; return self(); }
    public boolean isHovered() { return hovered; }

    public boolean contains(int px, int py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    public void updateHover(int mx, int my) {
        this.hovered = visible && enabled && contains(mx, my);
        for (AuraComponent<?> child : children) {
            child.updateHover(mx, my);
        }
    }

    public boolean mouseClicked(int mx, int my, int button) {
        if (!visible || !enabled) return false;

        // Check children first (top-most)
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i).mouseClicked(mx, my, button)) {
                return true;
            }
        }

        if (contains(mx, my)) {
            this.pressed = true;
            this.scaleSpring.ir(0.95f);
            if (onClick != null) {
                onClick.run();
                return true;
            }
        }
        return false;
    }

    public void mouseReleased(int mx, int my, int button) {
        if (pressed) {
            pressed = false;
            scaleSpring.alvo(1.0f);
        }
        for (AuraComponent<?> child : children) {
            child.mouseReleased(mx, my, button);
        }
    }

    /**
     * Renders this component and its children onto the canvas.
     */
    public abstract void render(AuraCanvas canvas, float partialTick);
}
