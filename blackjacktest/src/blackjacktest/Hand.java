package blackjacktest;

import java.util.ArrayList;
import java.util.List;

public class Hand {
    private final List<Card> cards = new ArrayList<>();

    public void addCard(Card card) {
        cards.add(card);
    }

    public void clear() {
        cards.clear();
    }

    public List<Card> getCards() {
        return cards;
    }

    /**
     * Calculates the best hand value, reducing Aces from 11→1
     * as needed to avoid busting.
     */
    public int getValue() {
        int total = 0;
        int aces  = 0;
        for (Card c : cards) {
            total += c.getNumericValue();
            if (c.getValue().equals("A")) aces++;
        }
        while (total > 21 && aces > 0) {
            total -= 10;
            aces--;
        }
        return total;
    }

    public boolean isBust()      { return getValue() > 21; }
    public boolean isBlackjack() { return cards.size() == 2 && getValue() == 21; }

    /** Two cards of equal numeric value — eligible to split. */
    public boolean canSplit() {
        return cards.size() == 2 &&
               cards.get(0).getNumericValue() == cards.get(1).getNumericValue();
    }

    /** Remove and return the last card (used when splitting a hand). */
    public Card removeLastCard() {
        return cards.remove(cards.size() - 1);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cards.size(); i++) {
            if (i > 0) sb.append("  ");
            sb.append(String.format("%-4s", cards.get(i).toString()));
        }
        sb.append("  (").append(getValue()).append(")");
        return sb.toString();
    }

    /** Show only the first card; hide the rest. */
    public String toStringHidden() {
        if (cards.isEmpty()) return "";
        return String.format("%-4s  [hidden]", cards.get(0).toString());
    }
}