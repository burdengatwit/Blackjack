package blackjacktest;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import java.util.ArrayList;
import java.util.List;

/**
 * BlackjackController – JavaFX GUI front-end for Blackjack.java logic.
 *
 * Game rules mirror Blackjack.java exactly:
 *   - 1–7 human players, each starting with 500 chips
 *   - Dealer stands on 17
 *   - Natural blackjack pays 3:2
 *   - Double down and split (up to 4 hands per player)
 *   - Blackjack on a split hand counts as 21, not a natural
 *   - Broke players are removed between rounds
 *
 * UI phases:
 *   SETUP       → collect player count and names
 *   BETTING     → each player enters a bet, then Deal
 *   PLAYER_TURN → hit / stand / double / split per hand
 *   RESULTS     → settle chips, offer next round or new game
 */
public class BlackjackController {

    // ── Constants (match Blackjack.java) ─────────────────────────────────────
    private static final int STARTING_CHIPS  = 500;
    private static final int DEALER_STAND_ON = 17;
    private static final int MAX_HANDS       = 4;

    // ── Game state ────────────────────────────────────────────────────────────
    private Deck         deck;
    private Player       dealer;
    private List<Player> players;

    private int playerIndex = 0;   // which player is currently acting
    private int handIndex   = 0;   // which hand of that player

    private enum Phase { SETUP, BETTING, PLAYER_TURN, RESULTS }
    private Phase phase = Phase.SETUP;

    // SETUP sub-state
    private int setupPlayerCount = 0;
    private int setupNameIndex   = 0;

    // ── Root layout ───────────────────────────────────────────────────────────
    private final BorderPane root = new BorderPane();

    // Table (card rows live here)
    private VBox tableBox;

    // Bottom area (swapped per phase)
    private VBox   bottomBox;
    private Label  msgLabel;

    // Phase panels
    private VBox      setupBox;
    private Label     setupPrompt;
    private TextField setupField;

    private VBox bettingBox;   // rebuilt each round

    private VBox   actionBox;
    private Button hitBtn, standBtn, doubleBtn, splitBtn;

    private VBox resultsBox;

    // ── Constructor ───────────────────────────────────────────────────────────
    public BlackjackController() {
        buildUI();
        startSetup();
    }

    public BorderPane getRoot() { return root; }

    // ── UI skeleton ───────────────────────────────────────────────────────────
    private void buildUI() {
        root.setStyle("-fx-background-color: #1d5e2a;");

        // Title
        Label title = new Label("♠  BLACKJACK  ♥");
        title.setFont(Font.font("Monospaced", FontWeight.BOLD, 30));
        title.setTextFill(Color.GOLD);
        VBox topBox = new VBox(title);
        topBox.setAlignment(Pos.CENTER);
        topBox.setPadding(new Insets(16, 0, 8, 0));
        root.setTop(topBox);

        // Table area
        tableBox = new VBox(8);
        tableBox.setPadding(new Insets(10, 20, 10, 20));
        tableBox.setAlignment(Pos.TOP_LEFT);
        ScrollPane scroll = new ScrollPane(tableBox);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;");
        root.setCenter(scroll);

        // Shared message label
        msgLabel = new Label("");
        msgLabel.setFont(Font.font("Monospaced", 13));
        msgLabel.setTextFill(Color.WHITE);
        msgLabel.setWrapText(true);
        msgLabel.setMaxWidth(720);
        msgLabel.setAlignment(Pos.CENTER);

        // Build phase panels
        setupBox   = buildSetupPanel();
        bettingBox = new VBox(8);
        bettingBox.setAlignment(Pos.CENTER);
        actionBox  = buildActionPanel();
        resultsBox = buildResultsPanel();

        bottomBox = new VBox(10, msgLabel);
        bottomBox.setAlignment(Pos.CENTER);
        bottomBox.setPadding(new Insets(10, 20, 18, 20));
        root.setBottom(bottomBox);
    }

    // ── Setup panel ──────────────────────────────────────────────────────────
    private VBox buildSetupPanel() {
        setupPrompt = new Label("");
        setupPrompt.setFont(Font.font("Monospaced", 14));
        setupPrompt.setTextFill(Color.WHITE);

        setupField = new TextField();
        setupField.setFont(Font.font("Monospaced", 14));
        setupField.setPrefWidth(200);
        setupField.setOnAction(e -> handleSetupInput());

        Button okBtn = styledBtn("OK", "#f0c040", "#000");
        okBtn.setOnAction(e -> handleSetupInput());

        HBox row = new HBox(10, setupField, okBtn);
        row.setAlignment(Pos.CENTER);

        VBox box = new VBox(8, setupPrompt, row);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    // ── Action panel ─────────────────────────────────────────────────────────
    private VBox buildActionPanel() {
        hitBtn    = styledBtn("Hit",    "#2e7d32", "#fff");
        standBtn  = styledBtn("Stand",  "#7b1a1a", "#fff");
        doubleBtn = styledBtn("Double", "#7a6000", "#fff");
        splitBtn  = styledBtn("Split",  "#1a3480", "#fff");

        hitBtn.setOnAction(e    -> handleHit());
        standBtn.setOnAction(e  -> handleStand());
        doubleBtn.setOnAction(e -> handleDouble());
        splitBtn.setOnAction(e  -> handleSplit());

        HBox row = new HBox(12, hitBtn, standBtn, doubleBtn, splitBtn);
        row.setAlignment(Pos.CENTER);

        VBox box = new VBox(8, row);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    // ── Results panel ────────────────────────────────────────────────────────
    private VBox buildResultsPanel() {
        Button nextRoundBtn = styledBtn("Next Round", "#f0c040", "#000");
        Button newGameBtn   = styledBtn("New Game",   "#555555", "#fff");
        nextRoundBtn.setOnAction(e -> startRound());
        newGameBtn.setOnAction(e   -> startSetup());

        HBox row = new HBox(12, nextRoundBtn, newGameBtn);
        row.setAlignment(Pos.CENTER);

        VBox box = new VBox(8, row);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    // ── Phase: SETUP ─────────────────────────────────────────────────────────
    private void startSetup() {
        deck    = new Deck();
        deck.shuffle();
        players = new ArrayList<>();
        dealer  = new Player("Dealer");

        setupPlayerCount = 0;
        setupNameIndex   = 0;

        tableBox.getChildren().clear();
        phase = Phase.SETUP;
        setupPrompt.setText("How many players? (1–7)");
        setupField.clear();
        showPanel(setupBox);
        setMsg("Welcome! Set up a new game.");
        setupField.requestFocus();
    }

    private void handleSetupInput() {
        String text = setupField.getText().trim();
        setupField.clear();

        if (setupPlayerCount == 0) {
            // Expecting player count
            try {
                int n = Integer.parseInt(text);
                if (n < 1 || n > 7) { setMsg("Enter a number from 1 to 7."); return; }
                setupPlayerCount = n;
                setupNameIndex   = 1;
                setupPrompt.setText("Name for Player 1:");
            } catch (NumberFormatException e) {
                setMsg("Enter a number from 1 to 7.");
            }
        } else {
            // Expecting a player name
            String name = text.isEmpty() ? "Player " + setupNameIndex : text;
            players.add(new Player(name, STARTING_CHIPS));
            setupNameIndex++;
            if (setupNameIndex > setupPlayerCount) {
                startRound();
            } else {
                setupPrompt.setText("Name for Player " + setupNameIndex + ":");
            }
        }
    }

    // ── Phase: ROUND START ────────────────────────────────────────────────────
    private void startRound() {
        // Remove broke players (mirrors removeBrokePlayers in Blackjack.java)
        players.removeIf(Player::isBroke);
        if (players.isEmpty()) {
            setMsg("Everyone is out of chips. Game over!");
            showPanel(newGameOnlyPanel());
            return;
        }

        // Reset all hands
        dealer.resetRound();
        for (Player p : players) p.resetRound();

        tableBox.getChildren().clear();
        rebuildTable(true);

        // Build betting panel fresh each round so chip counts are current
        buildBettingPanel();
        phase = Phase.BETTING;
        showPanel(bettingBox);
        setMsg("Place your bets, then click Deal.");
    }

    // ── Phase: BETTING ────────────────────────────────────────────────────────
    private void buildBettingPanel() {
        bettingBox.getChildren().clear();

        Label heading = new Label("--- Betting ---");
        heading.setFont(Font.font("Monospaced", FontWeight.BOLD, 14));
        heading.setTextFill(Color.GOLD);
        bettingBox.getChildren().add(heading);

        for (Player p : players) {
            Label nameLbl = new Label(p.getName() + "  (chips: " + p.getChips() + ")");
            nameLbl.setFont(Font.font("Monospaced", 13));
            nameLbl.setTextFill(Color.WHITE);
            nameLbl.setPrefWidth(220);

            TextField tf = new TextField();
            tf.setPromptText("1–" + p.getChips());
            tf.setFont(Font.font("Monospaced", 13));
            tf.setPrefWidth(100);
            tf.setUserData(p);   // tag so we can retrieve the player later

            HBox row = new HBox(10, nameLbl, tf);
            row.setAlignment(Pos.CENTER_LEFT);
            bettingBox.getChildren().add(row);
        }

        Button dealBtn = styledBtn("Deal", "#f0c040", "#000");
        dealBtn.setOnAction(e -> handleDeal());
        bettingBox.getChildren().add(dealBtn);
        bettingBox.setAlignment(Pos.CENTER);
    }

    private void handleDeal() {
        // Validate and place bets for every player
        for (Node node : bettingBox.getChildren()) {
            if (!(node instanceof HBox row)) continue;
            for (Node child : row.getChildren()) {
                if (!(child instanceof TextField tf)) continue;
                Player p = (Player) tf.getUserData();
                int bet;
                try {
                    bet = Integer.parseInt(tf.getText().trim());
                } catch (NumberFormatException ex) {
                    setMsg("Enter a valid number for " + p.getName() + ".");
                    return;
                }
                if (!p.placeBet(bet)) {
                    setMsg("Invalid bet for " + p.getName()
                           + ". Must be 1–" + p.getChips() + ".");
                    return;
                }
            }
        }

        // Deal two cards each, interleaved (player… dealer) as in Blackjack.java
        for (int i = 0; i < 2; i++) {
            for (Player p : players) p.getHand().addCard(deck.deal());
            dealer.getHand().addCard(deck.deal());
        }

        rebuildTable(true);   // hide dealer's hole card

        // Check dealer natural blackjack
        if (dealer.getHand().isBlackjack()) {
            rebuildTable(false);
            setMsg("Dealer has Blackjack!");
            settleAll();
            return;
        }

        // Begin player turns
        playerIndex = 0;
        handIndex   = 0;
        phase = Phase.PLAYER_TURN;
        advanceToNextPlayer();
    }

    // ── Phase: PLAYER TURN ────────────────────────────────────────────────────
    /**
     * Finds the next player/hand that needs to act.
     * Mirrors the while-loop in Blackjack.java playerTurn().
     */
    private void advanceToNextPlayer() {
        while (playerIndex < players.size()) {
            Player p = players.get(playerIndex);

            // Natural blackjack on the original (unsplit) hand → skip
            if (handIndex == 0 && p.handCount() == 1 && p.getHand(0).isBlackjack()) {
                setMsg(p.getName() + " has Blackjack!");
                playerIndex++;
                handIndex = 0;
                continue;
            }

            Hand hand = p.getHand(handIndex);

            // A split hand with only one card needs its second card
            if (hand.getCards().size() == 1) {
                hand.addCard(deck.deal());
            }

            // Already bust (e.g. after a double) → advance automatically
            if (hand.isBust()) {
                advanceHand();
                return;
            }

            // This hand needs the player's input
            showPanel(actionBox);
            refreshActionButtons();
            rebuildTable(true);
            String handInfo = p.handCount() > 1
                    ? "Hand " + (handIndex + 1) + " of " + p.handCount() + "  "
                    : "";
            setMsg(p.getName() + " — " + handInfo + "(bet: " + p.getBet(handIndex) + ")");
            return;
        }

        // All players done → dealer plays
        dealerTurn();
    }

    private void handleHit() {
        Player p    = players.get(playerIndex);
        Hand   hand = p.getHand(handIndex);
        hand.addCard(deck.deal());
        rebuildTable(true);
        if (hand.isBust()) {
            String label = p.handCount() > 1 ? " Hand " + (handIndex + 1) : "";
            setMsg(p.getName() + label + " — Bust! (" + hand.getValue() + ")");
            advanceHand();
        } else {
            refreshActionButtons();
        }
    }

    private void handleStand() {
        Player p = players.get(playerIndex);
        String label = p.handCount() > 1 ? " Hand " + (handIndex + 1) : "";
        setMsg(p.getName() + label + " stands at " + p.getHand(handIndex).getValue() + ".");
        advanceHand();
    }

    private void handleDouble() {
        Player p = players.get(playerIndex);
        if (!p.doubleDown(handIndex)) {
            setMsg("Not enough chips to double down.");
            return;
        }
        Hand hand = p.getHand(handIndex);
        hand.addCard(deck.deal());
        rebuildTable(true);
        String label = p.handCount() > 1 ? " Hand " + (handIndex + 1) : "";
        setMsg(p.getName() + label + " doubled — "
               + (hand.isBust() ? "Bust!" : hand.getValue() + "."));
        advanceHand();
    }

    private void handleSplit() {
        Player p = players.get(playerIndex);
        if (!p.split(handIndex)) {
            setMsg("Cannot split.");
            return;
        }
        // Current hand now has 1 card; deal its second card right away
        p.getHand(handIndex).addCard(deck.deal());
        rebuildTable(true);
        setMsg(p.getName() + " splits — playing Hand " + (handIndex + 1) + " first.");
        refreshActionButtons();
    }

    /** Move to the next hand or the next player. */
    private void advanceHand() {
        Player p = players.get(playerIndex);
        handIndex++;
        if (handIndex < p.handCount()) {
            advanceToNextPlayer();   // same player, next split hand
        } else {
            playerIndex++;
            handIndex = 0;
            advanceToNextPlayer();   // next player
        }
    }

    // ── Dealer turn (mirrors Blackjack.java dealerTurn) ───────────────────────
    private void dealerTurn() {
        rebuildTable(false);   // reveal hole card
        while (dealer.getHand().getValue() < DEALER_STAND_ON && !dealer.getHand().isBust()) {
            dealer.getHand().addCard(deck.deal());
        }
        rebuildTable(false);
        String dMsg = dealer.getHand().isBust()
                ? "Dealer busts! (" + dealer.getHand().getValue() + ")"
                : "Dealer stands at " + dealer.getHand().getValue() + ".";
        setMsg(dMsg);
        settleAll();
    }

    // ── Settlement (mirrors Blackjack.java settleAll) ─────────────────────────
    private void settleAll() {
        int     dealerVal  = dealer.getHand().getValue();
        boolean dealerBust = dealer.getHand().isBust();
        boolean dealerBJ   = dealer.getHand().isBlackjack();

        StringBuilder sb = new StringBuilder();

        for (Player p : players) {
            for (int i = 0; i < p.handCount(); i++) {
                Hand    hand  = p.getHand(i);
                int     bet   = p.getBet(i);
                int     pVal  = hand.getValue();
                boolean pBust = hand.isBust();
                boolean pBJ   = hand.isBlackjack() && p.handCount() == 1;
                String  label = p.handCount() > 1
                        ? p.getName() + " (hand " + (i + 1) + ")"
                        : p.getName();
                String result;

                if (pBust) {
                    result = "bust → lose " + bet;
                } else if (dealerBust) {
                    if (pBJ) { p.blackjackPayout(i); result = "Blackjack → win " + (int)(bet * 1.5); }
                    else     { p.winBet(i);           result = "dealer bust → win " + bet; }
                } else if (dealerBJ && !pBJ) {
                    result = "dealer Blackjack → lose " + bet;
                } else if (pBJ && !dealerBJ) {
                    p.blackjackPayout(i);
                    result = "Blackjack → win " + (int)(bet * 1.5);
                } else if (pBJ && dealerBJ) {
                    p.pushBet(i);
                    result = "both Blackjack → push";
                } else if (pVal > dealerVal) {
                    p.winBet(i);
                    result = pVal + " vs " + dealerVal + " → win " + bet;
                } else if (pVal == dealerVal) {
                    p.pushBet(i);
                    result = pVal + " vs " + dealerVal + " → push";
                } else {
                    result = pVal + " vs " + dealerVal + " → lose " + bet;
                }

                sb.append(String.format("%-22s %-32s [chips: %d]%n",
                        label, result, p.getChips()));
            }
        }

        phase = Phase.RESULTS;
        rebuildTable(false);
        setMsg(sb.toString().trim());
        showPanel(resultsBox);
    }

    // ── Table rendering ───────────────────────────────────────────────────────
    /**
     * Clears and redraws every seat row.
     * hideHole = true  → dealer's second card is face-down.
     */
    private void rebuildTable(boolean hideHole) {
        tableBox.getChildren().clear();

        // Dealer row
        tableBox.getChildren().add(
                buildHandRow("Dealer", dealer.getHand(), hideHole, false));

        // Separator
        Label sep = new Label("─".repeat(60));
        sep.setFont(Font.font("Monospaced", 11));
        sep.setTextFill(Color.color(1, 1, 1, 0.25));
        tableBox.getChildren().add(sep);

        // Player rows
        for (int pi = 0; pi < players.size(); pi++) {
            Player  p        = players.get(pi);
            boolean isActive = (phase == Phase.PLAYER_TURN && pi == playerIndex);

            if (p.handCount() == 1) {
                tableBox.getChildren().add(
                        buildHandRow(p.getName(), p.getHand(0), false, isActive && handIndex == 0));
            } else {
                for (int hi = 0; hi < p.handCount(); hi++) {
                    String lbl       = p.getName() + " H" + (hi + 1);
                    boolean active   = isActive && hi == handIndex;
                    tableBox.getChildren().add(
                            buildHandRow(lbl, p.getHand(hi), false, active));
                }
            }
        }
    }

    private HBox buildHandRow(String label, Hand hand, boolean hideHole, boolean highlight) {
        // Name
        Label nameLbl = new Label(String.format("%-16s", label));
        nameLbl.setFont(Font.font("Monospaced", FontWeight.BOLD, 13));
        nameLbl.setTextFill(highlight ? Color.GOLD : Color.LIGHTGRAY);

        // Cards
        HBox cardsBox = new HBox(5);
        cardsBox.setAlignment(Pos.CENTER_LEFT);
        List<Card> cards = hand.getCards();
        for (int i = 0; i < cards.size(); i++) {
            cardsBox.getChildren().add(
                    (hideHole && i == 1) ? cardBack() : cardFace(cards.get(i)));
        }

        // Score
        String scoreStr;
        if (hideHole && cards.size() >= 2) {
            scoreStr = "(" + cards.get(0).getNumericValue() + "+?)";
        } else {
            scoreStr = "(" + hand.getValue() + ")"
                    + (hand.isBust() ? " BUST" : "")
                    + (hand.isBlackjack() ? " BJ" : "");
        }
        Label scoreLbl = new Label(scoreStr);
        scoreLbl.setFont(Font.font("Monospaced", 13));
        scoreLbl.setTextFill(hand.isBust() ? Color.SALMON
                            : hand.isBlackjack() ? Color.GOLD
                            : Color.WHITE);

        HBox row = new HBox(10, nameLbl, cardsBox, scoreLbl);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(5, 10, 5, 10));
        if (highlight)
            row.setStyle("-fx-background-color: rgba(255,255,255,0.09);"
                       + "-fx-background-radius: 6;");
        return row;
    }

    // ── Card visuals ──────────────────────────────────────────────────────────
    private StackPane cardFace(Card card) {
        boolean red = card.getSuit().equals("Hearts") || card.getSuit().equals("Diamonds");
        String sym = switch (card.getSuit()) {
            case "Hearts"   -> "♥";
            case "Diamonds" -> "♦";
            case "Clubs"    -> "♣";
            case "Spades"   -> "♠";
            default -> card.getSuit();
        };
        Color ink = red ? Color.CRIMSON : Color.BLACK;

        // Top-left: value above suit
        Label topVal  = new Label(card.getValue());
        topVal.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        topVal.setTextFill(ink);

        Label topSuit = new Label(sym);
        topSuit.setFont(Font.font("Arial", 13));
        topSuit.setTextFill(ink);

        VBox topLeft = new VBox(0, topVal, topSuit);
        topLeft.setAlignment(Pos.TOP_LEFT);
        topLeft.setPadding(new Insets(3, 0, 0, 4));

        // Centre: large suit symbol
        Label centre = new Label(sym);
        centre.setFont(Font.font("Arial", 22));
        centre.setTextFill(ink);

        // Bottom-right: value above suit (rotated 180° visually via alignment)
        Label botVal  = new Label(card.getValue());
        botVal.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        botVal.setTextFill(ink);

        Label botSuit = new Label(sym);
        botSuit.setFont(Font.font("Arial", 13));
        botSuit.setTextFill(ink);

        VBox botRight = new VBox(0, botVal, botSuit);
        botRight.setAlignment(Pos.BOTTOM_RIGHT);
        botRight.setPadding(new Insets(0, 4, 3, 0));

        // Outer card pane
        StackPane pane = new StackPane();
        pane.setPrefSize(62, 88);
        pane.setMinSize(62, 88);
        pane.setStyle("-fx-background-color: white; -fx-background-radius: 6;"
                    + "-fx-border-color: #999; -fx-border-radius: 6; -fx-border-width: 1;");

        // Position corners
        StackPane.setAlignment(topLeft,  Pos.TOP_LEFT);
        StackPane.setAlignment(centre,   Pos.CENTER);
        StackPane.setAlignment(botRight, Pos.BOTTOM_RIGHT);
        pane.getChildren().addAll(topLeft, centre, botRight);
        return pane;
    }

    private StackPane cardBack() {
        Label q = new Label("?");
        q.setFont(Font.font("Arial", FontWeight.BOLD, 24));
        q.setTextFill(Color.WHITE);

        StackPane pane = new StackPane(q);
        pane.setPrefSize(62, 88);
        pane.setMinSize(62, 88);
        pane.setStyle("-fx-background-color: #2244aa; -fx-background-radius: 6;"
                    + "-fx-border-color: gold; -fx-border-radius: 6; -fx-border-width: 2;");
        return pane;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private void showPanel(Node panel) {
        bottomBox.getChildren().setAll(msgLabel, panel);
    }

    private void setMsg(String text) {
        msgLabel.setText(text);
    }

    private void refreshActionButtons() {
        if (playerIndex >= players.size()) return;
        Player  p    = players.get(playerIndex);
        Hand    hand = p.getHand(handIndex);
        int     bet  = p.getBet(handIndex);
        boolean first = hand.getCards().size() == 2;   // no hit taken yet

        doubleBtn.setDisable(!first || bet > p.getChips());
        splitBtn.setDisable(!first
                || !hand.canSplit()
                || p.handCount() >= MAX_HANDS
                || bet > p.getChips());
    }

    private VBox newGameOnlyPanel() {
        Button b = styledBtn("New Game", "#f0c040", "#000");
        b.setOnAction(e -> startSetup());
        VBox box = new VBox(b);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private Button styledBtn(String text, String bg, String fg) {
        Button b = new Button(text);
        b.setFont(Font.font("Monospaced", FontWeight.BOLD, 13));
        b.setStyle("-fx-background-color:" + bg + "; -fx-text-fill:" + fg + ";"
                 + "-fx-background-radius:5; -fx-padding:6 16 6 16; -fx-cursor:hand;");
        return b;
    }
}