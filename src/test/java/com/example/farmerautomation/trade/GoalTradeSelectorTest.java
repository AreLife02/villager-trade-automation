package com.example.farmerautomation.trade;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GoalTradeSelectorTest {
    private static TradeItem item(String name, int count) {
        return new TradeItem("minecraft:" + name, "minecraft:" + name, name, count);
    }

    private static OfferInfo earn(int index, String input, int inputCount, int outputCount, boolean outOfStock) {
        return OfferInfo.classify(index, List.of(item(input, inputCount)),
                item("emerald", outputCount), outOfStock, 0, 16);
    }

    private static TradeRule earnRule(String input) {
        return new TradeRule("farmer", TradeDirection.EARN, "minecraft:" + input, true);
    }

    private static Map<String, Integer> inventory(Object... values) {
        Map<String, Integer> result = new HashMap<>();
        for (int i = 0; i < values.length; i += 2) {
            result.put("minecraft:" + values[i], (Integer) values[i + 1]);
        }
        return result;
    }

    private static TradeSelector.Decision decide(List<OfferInfo> offers, List<TradeRule> rules,
                                                 Map<String, Integer> inventory, String itemId,
                                                 int remainingCount) {
        return TradeSelector.decideForGoal("farmer", offers, rules, new HashMap<>(), new HashSet<>(),
                inventory, rule -> false, itemId, remainingCount);
    }

    @Test
    void selectsOnlyAnActualOfferThatProducesTheRequestedItem() {
        var offer = earn(0, "carrot", 22, 1, false);

        var decision = decide(List.of(offer), List.of(earnRule("carrot")),
                inventory("carrot", 64), "minecraft:emerald", 8);

        assertInstanceOf(TradeSelector.Trade.class, decision);
        assertEquals(0, ((TradeSelector.Trade) decision).offer().index());
    }

    @Test
    void rejectsOffersThatProduceAnotherItem() {
        var offer = earn(0, "carrot", 22, 1, false);

        var decision = decide(List.of(offer), List.of(earnRule("carrot")),
                inventory("carrot", 64), "minecraft:bread", 8);

        assertEquals(TradeSelector.Kind.NO_OFFER, ((TradeSelector.Done) decision).kind());
    }

    @Test
    void skipsMatchingOffersThatAreOutOfStock() {
        var offer = earn(0, "carrot", 22, 1, true);

        var decision = decide(List.of(offer), List.of(earnRule("carrot")),
                inventory("carrot", 64), "minecraft:emerald", 8);

        assertEquals(TradeSelector.Kind.OUT_OF_STOCK, ((TradeSelector.Done) decision).kind());
    }

    @Test
    void reportsMissingInputsForMatchingOutput() {
        var offer = earn(0, "wheat", 20, 1, false);

        var decision = decide(List.of(offer), List.of(earnRule("wheat")),
                inventory("wheat", 19), "minecraft:emerald", 8);

        assertEquals(TradeSelector.Kind.MISSING_INPUT, ((TradeSelector.Done) decision).kind());
    }

    @Test
    void prefersAValidOfferThatDoesNotOvershootTheRemainingGoal() {
        var overshoot = earn(0, "carrot", 22, 4, false);
        var exact = earn(1, "wheat", 20, 1, false);

        var decision = decide(List.of(overshoot, exact),
                List.of(earnRule("carrot"), earnRule("wheat")),
                inventory("carrot", 64, "wheat", 40), "minecraft:emerald", 2);

        assertInstanceOf(TradeSelector.Trade.class, decision);
        assertEquals(1, ((TradeSelector.Trade) decision).offer().index());
    }

    @Test
    void refusesToTradeWhenEveryMatchingOfferWouldExceedTheRemainingGoal() {
        var overshoot = earn(0, "carrot", 22, 4, false);

        var decision = decide(List.of(overshoot), List.of(earnRule("carrot")),
                inventory("carrot", 64), "minecraft:emerald", 2);

        assertInstanceOf(TradeSelector.Done.class, decision);
        assertEquals(TradeSelector.Kind.NO_OFFER, ((TradeSelector.Done) decision).kind());
    }

    @Test
    void overshootingOfferDoesNotTriggerCarrotRefill() {
        var overshoot = earn(0, "carrot", 22, 4, false);

        var decision = TradeSelector.decideForGoal("farmer", List.of(overshoot),
                List.of(earnRule("carrot")), new HashMap<>(), new HashSet<>(),
                inventory("carrot", 0), rule -> true, "minecraft:emerald", 2);

        assertInstanceOf(TradeSelector.Done.class, decision);
        assertEquals(TradeSelector.Kind.NO_OFFER, ((TradeSelector.Done) decision).kind());
    }

    @Test
    void completedGoalDoesNotStartAnotherTrade() {
        var offer = earn(0, "carrot", 22, 1, false);

        var decision = decide(List.of(offer), List.of(earnRule("carrot")),
                inventory("carrot", 64), "minecraft:emerald", 0);

        assertEquals(TradeSelector.Kind.GOAL_COMPLETE, ((TradeSelector.Done) decision).kind());
    }

    @Test
    void goalModeMovesToAnotherMatchingOfferWhenTheFirstOfferIsOutOfStock() {
        var exhausted = earn(0, "carrot", 22, 1, true);
        var available = earn(1, "carrot", 24, 1, false);

        var decision = decide(List.of(exhausted, available), List.of(earnRule("carrot")),
                inventory("carrot", 64), "minecraft:emerald", 3);

        assertInstanceOf(TradeSelector.Trade.class, decision);
        assertEquals(1, ((TradeSelector.Trade) decision).offer().index());
    }

    @Test
    void goalModeMovesToAnotherMatchingOfferWhenTheFirstOfferWasBlockedThisVisit() {
        var blockedOffer = earn(0, "carrot", 22, 1, false);
        var available = earn(1, "carrot", 24, 1, false);

        var decision = TradeSelector.decideForGoal("farmer", List.of(blockedOffer, available),
                List.of(earnRule("carrot")), new HashMap<>(), Set.of(0),
                inventory("carrot", 64), rule -> false, "minecraft:emerald", 3);

        assertInstanceOf(TradeSelector.Trade.class, decision);
        assertEquals(1, ((TradeSelector.Trade) decision).offer().index());
    }
}
