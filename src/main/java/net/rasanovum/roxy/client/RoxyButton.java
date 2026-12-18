package net.rasanovum.roxy.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class RoxyButton {
    private RoxyButton() {}

    static Builder builder(Component message, Button.OnPress onPress) {
        return new Builder(message, onPress);
    }

    static final class Builder {
        private final Component message;
        private final Button.OnPress onPress;
        private int x;
        private int y;
        private int width;
        private int height;

        private Builder(Component message, Button.OnPress onPress) {
            this.message = message;
            this.onPress = onPress;
        }

        Builder bounds(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            return this;
        }

        Button build() {
            return new Button(x, y, width, height, message, onPress);
        }
    }
}
