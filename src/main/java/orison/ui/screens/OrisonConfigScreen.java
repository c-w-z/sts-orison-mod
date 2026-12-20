package orison.ui.screens;

import static orison.core.OrisonMod.makeID;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.helpers.input.InputHelper;
import com.megacrit.cardcrawl.screens.mainMenu.MainMenuScreen;
import com.megacrit.cardcrawl.screens.mainMenu.MenuCancelButton;
import com.megacrit.cardcrawl.screens.mainMenu.ScrollBar;

import orison.core.configs.JsonConfig;
import orison.core.configs.Version;
import orison.extensions.vanilla.VanillaExtension;
import orison.ui.components.ConfigScreenBgRenderer;
import orison.ui.components.SettingsList;
import orison.ui.components.SettingsScroll;
import orison.ui.components.TextLabel;
import orison.ui.components.panels.ConfigSlotPanel;
import orison.ui.components.panels.GlobalConfigOptionPanel;
import orison.ui.components.panels.OrisonDisplay;

public class OrisonConfigScreen {
    public static final String[] TEXT = CardCrawlGame.languagePack.getUIString(makeID(OrisonConfigScreen.class.getSimpleName())).TEXT;
    public static OrisonConfigScreen instance;

    public static final float TOP_BOTTOM_GAP = 2 * Settings.DEFAULT_SCROLL_LIMIT;
    public static final float DRAW_START_X = 400 * Settings.scale;
    public static final float DRAW_END_X = Settings.WIDTH - 250 * Settings.scale - ScrollBar.TRACK_W;
    public static final float DRAW_START_Y = Settings.HEIGHT - TOP_BOTTOM_GAP;
    public static final float ELEMENT_GAP = 100 * Settings.scale;
    public static final float ORISON_DISPLAY_CENTER_X = (350 * Settings.scale + DRAW_END_X) / 2;

    private final MenuCancelButton cancelButton = new MenuCancelButton();
    private final ConfigScreenBgRenderer bgRenderer = new ConfigScreenBgRenderer();
    private final SettingsList rows = new SettingsList(ELEMENT_GAP);
    private final GlobalConfigOptionPanel globalConfig = new GlobalConfigOptionPanel(DRAW_START_X, DRAW_END_X);
    private final ConfigSlotPanel presets = new ConfigSlotPanel(DRAW_START_X, DRAW_END_X, globalConfig::refresh);
    private final SettingsScroll scroll;
    private final SettingsList.Input input;

    public OrisonConfigScreen() {
        rows.add(presets);
        rows.add(new TextLabel(DRAW_START_X, TEXT[1]));
        rows.add(new OrisonDisplay(ORISON_DISPLAY_CENTER_X, VanillaExtension.commonOrisons, true));
        rows.add(new TextLabel(DRAW_START_X, TEXT[2]));
        rows.add(new OrisonDisplay(ORISON_DISPLAY_CENTER_X, VanillaExtension.eventOrisons, false));
        rows.add(new TextLabel(DRAW_START_X, TEXT[0]));
        rows.add(globalConfig);
        scroll = new SettingsScroll(rows, DRAW_START_Y, TOP_BOTTOM_GAP);
        input = new SettingsList.Input(rows, presets, presets::isConfirming, () -> OrisonPopup.instance.isOpen,
                scroll::update, bgRenderer::update);
    }

    public void open() {
        Version.cancelNotice();
        CardCrawlGame.sound.play("UNLOCK_PING");
        CardCrawlGame.mainMenuScreen.darken();
        cancelButton.show(CardCrawlGame.languagePack.getUIString("DungeonMapScreen").TEXT[1]);
        InputHelper.justClickedLeft = false;
        InputHelper.justReleasedClickLeft = false;
        presets.cancelConfirmation();
        scroll.reset();
        globalConfig.refresh();
    }

    public void close() {
        CardCrawlGame.mainMenuScreen.lighten();
        cancelButton.hide();
        CardCrawlGame.mainMenuScreen.screen = MainMenuScreen.CurScreen.MAIN_MENU;
        bgRenderer.close();
    }

    public void update() {
        if (!input.update())
            return;
        if (InputHelper.pressedEscape && presets.cancelConfirmation())
            InputHelper.pressedEscape = false;
        cancelButton.update();
        if (cancelButton.hb.clicked || InputHelper.pressedEscape) {
            InputHelper.pressedEscape = false;
            cancelButton.hb.clicked = false;
            close();
        }
    }

    public void render(SpriteBatch sb) {
        bgRenderer.render(sb);
        scroll.scrollbar.render(sb);
        rows.render(sb);
        cancelButton.render(sb);
        if (!OrisonPopup.instance.isOpen && JsonConfig.hasError())
            ConfigSlotPanel.renderSettingsError(sb);
    }
}
