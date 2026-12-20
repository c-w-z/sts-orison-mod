package orison.ui.components;

import java.util.function.Consumer;

public class HundredPercentSlider extends CustomRangeSlider {
    public HundredPercentSlider(float rightX, float initialValue, Consumer<Float> onChange) {
        super(rightX, initialValue, 0, 1, 0, true, onChange);
    }
}
