package blackjacktest;

public class Card {
    private final String suit;
    private final String value;

    public Card(String suit, String value) {
        this.suit = suit;
        this.value = value;
    }

    public String getSuit() { return suit; }
    public String getValue() { return value; }

    public int getNumericValue() {
        return switch (value) {
            case "A"  -> 11;
            case "K", "Q", "J" -> 10;
            default   -> Integer.parseInt(value);
        };
    }

    @Override
    public String toString() {
        String suitSymbol = switch (suit) {
            case "Hearts"   -> "♥";
            case "Diamonds" -> "♦";
            case "Clubs"    -> "♣";
            case "Spades"   -> "♠";
            default -> suit;
        };
        return value + suitSymbol;
    }
}