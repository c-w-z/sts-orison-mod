package orison.core.patches;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.evacipated.cardcrawl.modthespire.lib.LineFinder;
import com.evacipated.cardcrawl.modthespire.lib.Matcher;
import com.evacipated.cardcrawl.modthespire.lib.SpireInsertLocator;
import com.evacipated.cardcrawl.modthespire.lib.SpireInsertPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePatch2;
import com.evacipated.cardcrawl.modthespire.lib.SpirePostfixPatch;
import com.evacipated.cardcrawl.modthespire.lib.SpirePrefixPatch;
import com.megacrit.cardcrawl.rewards.RewardItem;
import com.megacrit.cardcrawl.rewards.RewardItem.RewardType;
import com.megacrit.cardcrawl.screens.CardRewardScreen;
import com.megacrit.cardcrawl.screens.CombatRewardScreen;
import com.megacrit.cardcrawl.ui.buttons.ProceedButton;

import javassist.CtBehavior;
import orison.core.abstracts.AbstractOrisonReward;
import orison.core.libs.OrisonDrop;
import orison.core.rewards.RandomAdvOrisonReward;
import orison.core.rewards.RandomOrisonReward;
import orison.core.savables.OrisonRng;

public class OrisonRewardPatch {

    private static final Logger logger = LogManager.getLogger(OrisonRewardPatch.class);

    @SpirePatch2(clz = CardRewardScreen.class, method = "takeReward")
    public static class CardRewardScreenPatch {
        @SpirePostfixPatch
        public static void Postfix(CardRewardScreen __instance) {
            if (__instance.rItem instanceof AbstractOrisonReward)
                ((AbstractOrisonReward) __instance.rItem).takeReward();
        }
    }

    @SpirePatch2(clz = CombatRewardScreen.class, method = "setupItemReward")
    public static class CombatRewardScreenPatch {

        @SpirePrefixPatch
        public static void Prefix() {
            // Remember OrisonRng counter before any rolled by OrisonRng
            OrisonRng.rememberCounter();
        }

        @SpireInsertPatch(locator = Locator.class)
        public static void Insert(CombatRewardScreen __instance) {
            OrisonDrop drop = OrisonDrop.inCurrentRoom();
            if (OrisonRng.get().randomBoolean(drop.chance))
                addNormalReward(__instance, drop);
            else
                logger.info("OrisonRng rolled NOT to generate orison reward");

            if (drop.extraAdvReward) {
                RandomAdvOrisonReward reward = new RandomAdvOrisonReward(drop.amount);
                if (reward.canAddToRewards())
                    __instance.rewards.add(reward);
                else
                    logger.error("RandomAdvOrisonReward.canAddToRewards() return false, drop extra reward failed");
            }
        }

        private static void addNormalReward(CombatRewardScreen __instance, OrisonDrop drop) {
            RewardItem lastReward = null;
            if (__instance.rewards.isEmpty()) {
                logger.error("setupItemReward: CombatRewardScreen.rewards is EMPTY");
            } else {
                lastReward = __instance.rewards.get(__instance.rewards.size() - 1);
                if (lastReward.type != RewardType.CARD || lastReward.cards == null || lastReward.cards.isEmpty())
                    lastReward = null;
            }

            RandomOrisonReward reward = new RandomOrisonReward(drop.amount, drop.advChance);
            if (reward.canAddToRewards()) {
                __instance.rewards.add(reward);
                if (drop.linked && lastReward != null)
                    RewardLinkPatch.setRewardLink(reward, lastReward);
            } else {
                logger.error("RandomOrisonReward.canAddToRewards() return false, drop reward failed");
            }
        }

        private static class Locator extends SpireInsertLocator {
            @Override
            public int[] Locate(CtBehavior ctMethodToPatch) throws Exception {
                Matcher matcher = new Matcher.MethodCallMatcher(ProceedButton.class, "show");
                return LineFinder.findInOrder(ctMethodToPatch, matcher);
            }
        }
    }
}
