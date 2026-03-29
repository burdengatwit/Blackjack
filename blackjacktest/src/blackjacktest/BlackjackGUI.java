package blackjacktest;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class BlackjackGUI extends Application {
    
    @Override
    public void start(Stage primaryStage) {
        BlackjackController controller = new BlackjackController();
        
        Scene scene = new Scene(controller.getRoot(), 1200, 800);
        
        primaryStage.setTitle("Blackjack - Casino Edition");
        primaryStage.setScene(scene);
        primaryStage.setResizable(true);
        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(700);
        primaryStage.show();
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}