package blackjacktest;

import java.util.ArrayList;
import java.util.List;

public class Player {

    private static final int MAX_HANDS = 4; // up to 3 re-splits

    private final String        name;
    private final List<Hand>    hands = new ArrayList<>();
    private final List<Integer> bets  = new ArrayList<>();
    private int     chips;
    private boolean isDealer;

    // ── Constructors ─────────────────────────────────────────────────────────

    public Player(String name, int startingChips) {
        this.name     = name;
        this.chips    = startingChips;
        this.isDealer = false;
        hands.add(new Hand());
        bets.add(0);
    }

    /** Dealer constructor (no chips needed). */
    public Player(String name) {
        this(name, 0);
        this.isDealer = true;
    }

    // ── Accessors ────────────────────────────────────────────────────────────

    public String     getName()  { return name; }
    public int        getChips() { return chips; }
    public boolean    isDealer() { return isDealer; }
    public boolean    isBroke()  { return chips <= 0; }

    /** Primary hand — used by the dealer and for initial deal. */
    public Hand       getHand()             { return hands.get(0); }
    public List<Hand> getHands()            { return hands; }
    public int        handCount()           { return hands.size(); }
    public Hand       getHand(int i)        { return hands.get(i); }
    public int        getBet(int i)         { return bets.get(i); }

    // ── Betting ──────────────────────────────────────────────────────────────

    public boolean placeBet(int amount) {
        if (amount < 1 || amount > chips) return false;
        bets.set(0, amount);
        chips -= amount;
        return true;
    }

    // ── Double Down ──────────────────────────────────────────────────────────

    /** Double the bet for the given hand. Returns false if player can't afford it. */
    public boolean doubleDown(int handIndex) {
        int bet = bets.get(handIndex);
        if (bet > chips) return false;
        chips -= bet;
        bets.set(handIndex, bet * 2);
        return true;
    }

    // ── Split ────────────────────────────────────────────────────────────────

    /**
     * Split the hand at handIndex. The second card moves to a new hand inserted
     * immediately after. An equal bet is deducted from chips.
     */
    public boolean split(int handIndex) {
        if (hands.size() >= MAX_HANDS)      return false;
        Hand original = hands.get(handIndex);
        if (!original.canSplit())           return false;
        int bet = bets.get(handIndex);
        if (bet > chips)                    return false;

        Card splitCard = original.removeLastCard();
        Hand newHand   = new Hand();
        newHand.addCard(splitCard);

        hands.add(handIndex + 1, newHand);
        bets.add(handIndex + 1, bet);
        chips -= bet;
        return true;
    }

    // ── Settlement ───────────────────────────────────────────────────────────

    public void winBet(int handIndex)        { chips += bets.get(handIndex) * 2; }
    public void pushBet(int handIndex)       { chips += bets.get(handIndex); }
    public void blackjackPayout(int handIndex) {
        chips += (int)(bets.get(handIndex) * 2.5); // 3:2
    }

    // ── Round reset ──────────────────────────────────────────────────────────

    public void resetRound() {
        hands.clear();
        bets.clear();
        hands.add(new Hand());
        bets.add(0);
    }
}