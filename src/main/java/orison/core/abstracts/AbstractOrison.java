package orison.core.abstracts;

import java.util.ArrayList;
import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.megacrit.cardcrawl.actions.utility.UseCardAction;
import com.megacrit.cardcrawl.cards.AbstractCard;
import com.megacrit.cardcrawl.cards.AbstractCard.CardColor;
import com.megacrit.cardcrawl.cards.AbstractCard.CardRarity;
import com.megacrit.cardcrawl.cards.AbstractCard.CardType;
import com.megacrit.cardcrawl.cards.CardGroup;
import com.megacrit.cardcrawl.core.AbstractCreature;
import com.megacrit.cardcrawl.core.CardCrawlGame;
import com.megacrit.cardcrawl.core.Settings;
import com.megacrit.cardcrawl.dungeons.AbstractDungeon;
import com.megacrit.cardcrawl.localization.UIStrings;

import basemod.Pair;
import basemod.abstracts.AbstractCardModifier;
import basemod.helpers.CardModifierManager;
import basemod.helpers.TooltipInfo;
import static orison.core.OrisonMod.makeID;
import static orison.core.OrisonMod.makeOrisonPath;

import orison.core.configs.JsonConfig;
import orison.core.configs.JsonConfigData;
import orison.core.configs.JsonConfigData.OrisonData;
import orison.core.interfaces.AtStartOfTurnModifier;
import orison.core.relics.AprilTribute;
import orison.core.relics.DeusExMachina;
import static orison.utils.GeneralUtils.removePrefix;
import orison.utils.TexLoader;

/*
 * 所有繼承AbstractOrison的class都要：
 * 1. 標上@SaveIgnore
 * 2. 有一個無參數Constructor，用於OrisonLib中的AutoAdd
 */
public abstract class AbstractOrison extends AbstractCardModifier implements AtStartOfTurnModifier {

    private static final Logger logger = LogManager.getLogger(AbstractOrison.class);

    public static final UIStrings uiStrings = CardCrawlGame.languagePack
            .getUIString(makeID(AbstractOrison.class.getSimpleName()));

    public static final float DEFAULT_RARITY = 100F;

    public enum UseType {
        INFINITE,
        FINITE_TURN,
        FINITE_BATTLE,
        // TODO: 增加COOLDOWN_TURN(冷卻至少1回合)
    }

    public String id = "";
    public boolean adv = false;
    public boolean hasAdv = true;
    public boolean hasDisabledImg = false;
    protected Texture image = null;
    protected Texture advImage = null;
    protected Texture disabledImage = null;
    protected Texture advDisabledImage = null;

    public String eventID = null;

    protected int usesThisTurn = 0;
    protected int usesThisBattle = 0;

    public AbstractOrison(String id, boolean hasAdv, boolean hasDisabledImg, boolean adv) {
        this.id = id;
        this.hasAdv = hasAdv;
        this.hasDisabledImg = hasDisabledImg;
        if (hasAdv)
            this.adv = adv;
        initializeImages();
    }

    protected void initializeImages() {
        image = TexLoader.getTexture(makeOrisonPath(removePrefix(id) + ".png"));
        if (hasDisabledImg)
            disabledImage = TexLoader.getTexture(makeOrisonPath(removePrefix(id) + "Disabled.png"));
        if (hasAdv) {
            advImage = TexLoader.getTexture(makeOrisonPath("Adv" + removePrefix(id) + ".png"));
            if (hasDisabledImg)
                advDisabledImage = TexLoader.getTexture(makeOrisonPath("Adv" + removePrefix(id) + "Disabled.png"));
        }
    }

    public boolean isDisabled() {
        if (AbstractDungeon.player != null && AbstractDungeon.player.hasRelic(AprilTribute.ID) && usesThisTurn >= 1)
            return true;
        switch (getUseType()) {
            case INFINITE:
                return getUseLimit() <= 0;
            case FINITE_TURN:
                return usesThisTurn >= getUseLimit();
            case FINITE_BATTLE:
                return usesThisBattle >= getUseLimit();
            default:
                return false;
        }
    }

    public OrisonData getDefaultSettings() {
        return new OrisonData(new ArrayList<>(getValueList()), getDefaultUseType(), getDefaultUseLimit(), getDefaultRarity());
    }

    public boolean canSetRarity() {
        return true;
    }

    protected float getDefaultRarity() {
        return 1.0F;
    }

    public float getRarity() {
        return JsonConfig.getOrisonData(this).rarity;
    }

    public void saveRarity(float rarity) {
        JsonConfig.editOrison(this, data -> data.rarity = rarity);
    }

    public boolean canSetUseType() {
        return true;
    }

    protected UseType getDefaultUseType() {
        return UseType.INFINITE;
    }

    public UseType getUseType() {
        return JsonConfig.getOrisonData(this).useType;
    }

    public void saveUseType(UseType newType) {
        JsonConfig.editOrison(this, data -> data.useType = newType);
    }

    public boolean canSetUseLimit() {
        return true;
    }

    protected int getDefaultUseLimit() {
        return 1;
    }

    public int getUseLimit() {
        return JsonConfig.getOrisonData(this).useLimit;
    }

    public void saveUseLimit(int newUses) {
        JsonConfig.editOrison(this, data -> data.useLimit = newUses);
    }

    public abstract List<Integer> getValueList();

    public int getValueCount() {
        return getValueList().size();
    }

    public int getValueMinForConfig(int index) {
        return 0;
    }

    public int getValueMaxForConfig(int index) {
        return 10;
    }

    public int getValue(int index) {
        return JsonConfig.getOrisonData(this).values.get(index);
    }

    public void saveValue(int index, int newVal) {
        JsonConfig.editOrison(this, data -> data.values.set(index, newVal));
    }

    public int getModifiedValue(int index) {
        int base = getValue(index);
        if (AbstractDungeon.player != null && AbstractDungeon.player.hasRelic(AprilTribute.ID))
            base *= 2;
        return base;
    }

    @Override
    public boolean onBattleStart(AbstractCard card) {
        usesThisTurn = 0;
        usesThisBattle = 0;
        return false;
    }

    @Override
    public void atStartOfTurn(AbstractCard card, CardGroup group) {
        usesThisTurn = 0;
    }

    @Override
    public void onUse(AbstractCard card, AbstractCreature target, UseCardAction action) {
        logger.info("onUse: id: " + id + ", type: " + getUseType().name() + ", useLimit: " + getUseLimit());
        if (isDisabled())
            return;
        takeEffectOnUse(card, target, action);
        usesThisTurn++;
        usesThisBattle++;
    }

    protected abstract void takeEffectOnUse(AbstractCard card, AbstractCreature target, UseCardAction action);

    public abstract AbstractOrison newInstance(boolean adv);

    /**
     * Makes this new Orison Advanced if the player has Deus Ex Machina. Call it for each Orison that the player
     * gets, before the game shows it. A copy or a loaded save keeps the form of the Orison, so the relic does not
     * change the Orisons that the player had before it.
     */
    public AbstractOrison obtain() {
        if (!adv && advWhenObtained()) {
            logger.info("relic DeusExMachina take effect");
            adv = true;
        }
        return this;
    }

    /** True if this Orison is Advanced when the player gets it now. */
    public boolean advWhenObtained() {
        return adv || (hasAdv && AbstractDungeon.player != null && AbstractDungeon.player.hasRelic(DeusExMachina.ID));
    }

    public AbstractOrison newInstance() {
        return newInstance(false);
    }

    @Override
    public AbstractCardModifier makeCopy() {
        return newInstance(adv);
    }

    @Override
    public String identifier(AbstractCard card) {
        return id;
    }

    public static boolean canAttachOrison(AbstractCard card) {
        JsonConfigData settings = JsonConfig.getConfig();
        if (!settings.CAN_ATTACH_ON_UNPLAYABLE_CARD && card.cost < -1)
            return false;
        if (!settings.CAN_ATTACH_ON_STATUS && card.type == CardType.STATUS)
            return false;
        if (!settings.CAN_ATTACH_ON_CURSE
                && (card.type == CardType.CURSE || card.rarity == CardRarity.CURSE))
            return false;
        return settings.CAN_ATTACH_ON_COLORLESS || card.color != CardColor.COLORLESS;
    }

    public static void removeAllOrisons(AbstractCard card) {
        ArrayList<AbstractCardModifier> removed = new ArrayList<>();
        CardModifierManager.modifiers(card).removeIf(m -> {
            if (m instanceof AbstractOrison) {
                removed.add(m);
                return true;
            }
            return false;
        });
        removed.forEach(m -> m.onRemove(card));
    }

    @Override
    public boolean shouldApply(AbstractCard card) {
        if (!canAttachOrison(card))
            return false;
        removeAllOrisons(card);
        return true;
    }

    @Override
    public List<TooltipInfo> additionalTooltips(AbstractCard card) {
        List<TooltipInfo> tooltipInfos = new ArrayList<>();
        tooltipInfos.add(new TooltipInfo(getTitle(), getTotalDescription()));
        return tooltipInfos;
    }

    public String getTotalDescription() {
        if (!canSetUseType() && getUseType() == UseType.INFINITE)
            return getDescription();

        String desc = getDescription();
        int useLimit = getUseLimit();
        String postfix = "";
        switch (getUseType()) {
            case INFINITE:
                if (useLimit > 0)
                    postfix = uiStrings.TEXT_DICT.get(UseType.INFINITE.name());
                else
                    postfix = uiStrings.TEXT_DICT.get("DISABLED");
                break;
            case FINITE_TURN:
                postfix = String.format(
                        uiStrings.TEXT_DICT.get(UseType.FINITE_TURN.name()),
                        useLimit, useLimit - usesThisTurn);
                break;
            case FINITE_BATTLE:
                postfix = String.format(
                        uiStrings.TEXT_DICT.get(UseType.FINITE_BATTLE.name()),
                        useLimit, useLimit - usesThisTurn);
                break;
            default:
                break;
        }
        return desc + postfix;
    }

    public abstract String getTitle();

    protected abstract String getDescription();

    @Override
    public void onRender(AbstractCard card, SpriteBatch sb) {
        if (card.isFlipped || card.isLocked)
            return;
        Pair<Texture, Color> imgAndColor = getImageAndColor();
        Vector2 offset = new Vector2(-115, 115);
        onRenderHelper(sb, card, imgAndColor.getKey(), offset, 80, 80, imgAndColor.getValue());
    }

    @Override
    public void onSingleCardViewRender(AbstractCard card, SpriteBatch sb) {
        if (card.isFlipped || card.isLocked)
            return;
        Pair<Texture, Color> imgAndColor = getImageAndColor();
        Vector2 offset = new Vector2(-230, 230);
        onSCVRenderHelper(sb, card, imgAndColor.getKey(), offset, 160, 160, imgAndColor.getValue());
    }

    public Pair<Texture, Color> getImageAndColor() {
        Texture toDraw = (hasAdv && adv) ? advImage : image;
        boolean disabled = isDisabled();
        Color color = (disabled && !hasDisabledImg) ? Color.GRAY : Color.WHITE;
        if (disabled && hasDisabledImg)
            toDraw = (hasAdv && adv) ? advDisabledImage : disabledImage;
        return new Pair<>(toDraw, color);
    }

    public static void onSCVRenderHelper(SpriteBatch sb, AbstractCard card, Texture img,
            Vector2 offset, float width, float height, Color color) {
        sb.setColor(color);
        float cX = Settings.WIDTH / 2F + offset.x;
        float cY = Settings.HEIGHT / 2F + offset.y;
        sb.draw(img,
                cX - width / 2f,
                cY - height / 2f,
                width / 2F, height / 2F,
                width, height,
                Settings.scale, Settings.scale,
                card.angle, 0, 0,
                img.getWidth(), img.getHeight(),
                false, false);
    }

    public static void onRenderHelper(SpriteBatch sb, AbstractCard card, Texture img, Vector2 offset,
            float width, float height, Color color) {
        if (card.angle != 0.0F)
            offset.rotate(card.angle);
        offset.scl(Settings.scale * card.drawScale);
        float cX = card.current_x + offset.x;
        float cY = card.current_y + offset.y;
        sb.setColor(new Color(color.r, color.g, color.b, card.transparency));
        sb.draw(img,
                cX - width / 2f,
                cY - height / 2f,
                width / 2f, height / 2f,
                width, height,
                card.drawScale * Settings.scale,
                card.drawScale * Settings.scale,
                card.angle, 0, 0,
                img.getWidth(), img.getHeight(),
                false, false);
    }
}
