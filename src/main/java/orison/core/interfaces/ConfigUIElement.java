package orison.core.interfaces;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

public interface ConfigUIElement {
    float getHeight();

    void setY(float y);

    default void update() {}

    void render(SpriteBatch sb);
}
