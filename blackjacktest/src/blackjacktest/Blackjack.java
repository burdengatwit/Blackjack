package blackjacktest;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
 
public class Blackjack {
 
    private static final int STARTING_CHIPS  = 500;
    private static final int DEALER_STAND_ON = 17;
    private static final int MAX_HANDS       = 4;   // max hands per player after splits
 
    private final Deck         deck    = new Deck();
    private final List<Player> players = new ArrayList<>();
    private Player             dealer;
    private final Scanner      scanner = new Scanner(System.in);
 
    // ── Entry point ──────────────────────────────────────────────────────────
 
    public static void main(String[] args) {
        new Blackjack().run();
    }
 
    private void run() {
        printBanner();
        setupPlayers();
        deck.shuffle();
 
        while (true) {
            playRound();
            removeBrokePlayers();
            if (players.isEmpty()) {
                System.out.println("\n  Everyone is out of chips. Game over!");
                break;
            }
            System.out.print("\n  Play another round? (y/n): ");
            if (!scanner.nextLine().trim().equalsIgnoreCase("y")) {
                System.out.println("\n  Thanks for playing! Final chip counts:");
                for (Player p : players)
                    System.out.printf("    %-12s %d chips%n", p.getName(), p.getChips());
                break;
            }
        }
    }
 
    // ── Setup ────────────────────────────────────────────────────────────────
 
    private void setupPlayers() {
        int count = 0;
        while (count < 1 || count > 7) {
            System.out.print("  How many players? (1–7): ");
            try { count = Integer.parseInt(scanner.nextLine().trim()); }
            catch (NumberFormatException e) { /* retry */ }
        }
        for (int i = 1; i <= count; i++) {
            System.out.printf("  Enter name for Player %d: ", i);
            String name = scanner.nextLine().trim();
            if (name.isEmpty()) name = "Player " + i;
            players.add(new Player(name, STARTING_CHIPS));
        }
        dealer = new Player("Dealer");
    }
 
    // ── Round ────────────────────────────────────────────────────────────────
 
    private void playRound() {
        System.out.println("\n" + "─".repeat(60));
        System.out.println("  NEW ROUND");
        System.out.println("─".repeat(60));
 
        dealer.resetRound();
        for (Player p : players) p.resetRound();
 
        bettingPhase();
 
        // Deal two cards to each player, then dealer
        for (int i = 0; i < 2; i++) {
            for (Player p : players) p.getHand().addCard(deck.deal());
            dealer.getHand().addCard(deck.deal());
        }
 
        printTable(true);
 
        // Check dealer natural blackjack
        if (dealer.getHand().isBlackjack()) {
            System.out.println("\n  Dealer has Blackjack.");
            printTable(false);
            settleAll();
            return;
        }
 
        // Player turns
        for (Player p : players) {
            if (p.getHand().isBlackjack()) {
                System.out.printf("%n  %s has Blackjack. 🎉%n", p.getName());
                continue;
            }
            playerTurn(p);
        }
 
        dealerTurn();
        printTable(false);
        settleAll();
    }
 
    // ── Betting ──────────────────────────────────────────────────────────────
 
    private void bettingPhase() {
        System.out.println("\n  --- Betting ---");
        for (Player p : players) {
            int bet = 0;
            while (bet < 1) {
                System.out.printf("  %s, you have %d chips. Enter bet (1–%d): ",
                        p.getName(), p.getChips(), p.getChips());
                try { bet = Integer.parseInt(scanner.nextLine().trim()); }
                catch (NumberFormatException e) { bet = 0; }
                if (!p.placeBet(bet)) {
                    System.out.println("  Invalid bet. Try again.");
                    bet = 0;
                }
            }
            System.out.printf("  %s bets %d chips.%n", p.getName(), bet);
        }
    }
 
    // ── Player turn ──────────────────────────────────────────────────────────
 
    /**
     * Plays all of a player's hands in order.
     * New split hands are inserted right after the current one, so the
     * enhanced for-loop index tracks correctly as we iterate.
     */
    private void playerTurn(Player p) {
        System.out.printf("%n  === %s's turn ===%n", p.getName());
 
        // We use an index loop because splits add new hands dynamically
        int handIndex = 0;
        while (handIndex < p.handCount()) {
            playOneHand(p, handIndex);
            handIndex++;
        }
    }
 
    private void playOneHand(Player p, int handIndex) {
        Hand hand = p.getHand(handIndex);
        int  bet  = p.getBet(handIndex);
        boolean firstAction = true;
 
        // If this hand came from a split and has only one card, deal a second
        if (hand.getCards().size() == 1) {
            hand.addCard(deck.deal());
            System.out.printf("  [Hand %d after split] %s%n", handIndex + 1, hand);
            // Blackjack on a split Ace counts as 21, not a natural BJ
        }
 
        String handLabel = p.handCount() > 1
                ? String.format("Hand %d (bet: %d)", handIndex + 1, bet)
                : String.format("(bet: %d)", bet);
 
        while (!hand.isBust()) {
            System.out.printf("  %s — %s  → %s%n", p.getName(), handLabel, hand);
 
            // Build the menu dynamically
            boolean canDouble = firstAction && p.getChips() >= bet;
            boolean canSplit  = firstAction
                                && hand.canSplit()
                                && p.handCount() < MAX_HANDS
                                && p.getChips() >= bet;
 
            StringBuilder menu = new StringBuilder("  (h)it, (s)tay");
            if (canDouble) menu.append(", (d)ouble down");
            if (canSplit)  menu.append(", (sp)lit");
            menu.append(": ");
            System.out.print(menu);
 
            String choice = scanner.nextLine().trim().toLowerCase();
 
            if (choice.equals("h")) {
                hand.addCard(deck.deal());
                firstAction = false;
                if (hand.isBust())
                    System.out.printf("  Hand: %s  → BUST!%n", hand);
 
            } else if (choice.equals("s")) {
                System.out.printf("  %s stands at %d.%n", p.getName(), hand.getValue());
                return;
 
            } else if (choice.equals("d") && canDouble) {
                if (p.doubleDown(handIndex)) {
                    hand.addCard(deck.deal());
                    System.out.printf("  Doubled! Hand: %s%n", hand);
                    if (hand.isBust())
                        System.out.printf("  → BUST!%n");
                    return; // one card only, then done
                } else {
                    System.out.println("  Not enough chips to double down.");
                }
 
            } else if (choice.equals("sp") && canSplit) {
                if (p.split(handIndex)) {
                    System.out.printf("  Split! Playing Hand %d first.%n", handIndex + 1);
                    // After split, current hand has 1 card; deal the second now
                    hand.addCard(deck.deal());
                    System.out.printf("  [Hand %d] %s%n", handIndex + 1, hand);
                    firstAction = true; // fresh two-card hand — options reset
                } else {
                    System.out.println("  Cannot split (max hands reached or insufficient chips).");
                }
 
            } else {
                System.out.println("  Invalid choice. Try again.");
            }
        }
    }
 
    // ── Dealer turn ──────────────────────────────────────────────────────────
 
    private void dealerTurn() {
        System.out.println("\n  --- Dealer's turn ---");
        System.out.printf("  Dealer reveals: %s%n", dealer.getHand());
        while (dealer.getHand().getValue() < DEALER_STAND_ON) {
            System.out.println("  Dealer hits.");
            dealer.getHand().addCard(deck.deal());
            System.out.printf("  Dealer hand: %s%n", dealer.getHand());
        }
        if (dealer.getHand().isBust())
            System.out.println("  Dealer busts.");
        else
            System.out.printf("  Dealer stands at %d.%n", dealer.getHand().getValue());
    }
 
    // ── Settlement ───────────────────────────────────────────────────────────
 
    private void settleAll() {
        System.out.println("\n  --- Results ---");
        int     dealerVal  = dealer.getHand().getValue();
        boolean dealerBust = dealer.getHand().isBust();
        boolean dealerBJ   = dealer.getHand().isBlackjack();
 
        for (Player p : players) {
            for (int i = 0; i < p.handCount(); i++) {
                Hand    hand  = p.getHand(i);
                int     bet   = p.getBet(i);
                int     pVal  = hand.getValue();
                boolean pBust = hand.isBust();
                // Blackjack only counts on a non-split original hand
                boolean pBJ   = hand.isBlackjack() && p.handCount() == 1;
                String  label = p.handCount() > 1
                        ? p.getName() + " (hand " + (i + 1) + ")"
                        : p.getName();
                String result;
 
                if (pBust) {
                    result = "BUST → lose " + bet;
                } else if (dealerBust) {
                    if (pBJ) { p.blackjackPayout(i); result = "BLACKJACK → win " + (int)(bet * 1.5); }
                    else     { p.winBet(i);           result = "dealer bust → win " + bet; }
                } else if (dealerBJ && !pBJ) {
                    result = "dealer blackjack → lose " + bet;
                } else if (pBJ && !dealerBJ) {
                    p.blackjackPayout(i);
                    result = "BLACKJACK → win " + (int)(bet * 1.5);
                } else if (pBJ && dealerBJ) {
                    p.pushBet(i);
                    result = "both blackjack → push";
                } else if (pVal > dealerVal) {
                    p.winBet(i);
                    result = pVal + " vs " + dealerVal + " → win " + bet;
                } else if (pVal == dealerVal) {
                    p.pushBet(i);
                    result = pVal + " vs " + dealerVal + " → push";
                } else {
                    result = pVal + " vs " + dealerVal + " → lose " + bet;
                }
 
                System.out.printf("  %-20s %-35s  [chips: %d]%n",
                        label, result, p.getChips());
            }
        }
    }
 
    // ── Helpers ──────────────────────────────────────────────────────────────
 
    private void printTable(boolean hideDealer) {
        System.out.println();
        if (hideDealer)
            System.out.printf("  %-10s %s%n", "Dealer:", dealer.getHand().toStringHidden());
        else
            System.out.printf("  %-10s %s%n", "Dealer:", dealer.getHand());
 
        for (Player p : players) {
            if (p.handCount() == 1) {
                System.out.printf("  %-10s %s%n", p.getName() + ":", p.getHand());
            } else {
                for (int i = 0; i < p.handCount(); i++)
                    System.out.printf("  %-10s %s%n",
                            p.getName() + " H" + (i + 1) + ":", p.getHand(i));
            }
        }
    }
 
    private void removeBrokePlayers() {
        players.removeIf(p -> {
            if (p.isBroke()) {
                System.out.printf("%n  %s is out of chips.%n", p.getName());
                return true;
            }
            return false;
        });
    }
 
    private void printBanner() {
        System.out.println("""
                ╔══════════════════════════════════════╗
                ║          ♠  BLACKJACK  ♥             ║
                ║    Multi-Player Console Edition      ║
                ╚══════════════════════════════════════╝
                """);
    }
}
 