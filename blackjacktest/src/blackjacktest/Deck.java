package blackjacktest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Deck {
    private final List<Card> cards = new ArrayList<>();

    private static final String[] SUITS  = {"Hearts", "Diamonds", "Clubs", "Spades"};
    private static final String[] VALUES = {"A","2","3","4","5","6","7","8","9","10","J","Q","K"};

    public Deck() {
        build();
    }

    private void build() {
        cards.clear();
        for (String suit : SUITS)
            for (String value : VALUES)
                cards.add(new Card(suit, value));
    }

    public void shuffle() {
        Collections.shuffle(cards);
    }

    /** Draw the top card; rebuild and reshuffle if empty. */
    public Card deal() {
        if (cards.isEmpty()) {
            build();
            shuffle();
            System.out.println("  [Deck reshuffled]");
        }
        return cards.remove(cards.size() - 1);
    }

    public int size() { return cards.size(); }
}