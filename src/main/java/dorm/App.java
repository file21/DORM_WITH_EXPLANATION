package dorm;

import dorm.dao.DaoFactory;
import dorm.service.DatabaseDormService;
import dorm.ui.LoginViewDb;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * App
 *
 * JavaFX entry point. Wires repositories -> service -> first screen (login).
 *
 * <p><b>Layer:</b> Domain model.
 */

public class App extends Application {
    @Override
    public void start(Stage stage) {
        // --- Wiring (manual dependency injection) ---
        // Repositories = persistence (CSV).
        // Service = business rules / workflow.
        // UI = JavaFX screens that call the service.
        DatabaseDormService service = new DatabaseDormService(
            DaoFactory.createUserRepository(),
            DaoFactory.createStudentRepository(),
            DaoFactory.createApplicationRepository(),
            DaoFactory.createAnnouncementRepository(),
            DaoFactory.createMessageRepository()
        );
        
        LoginViewDb loginView = new LoginViewDb(service, stage);

        Scene scene = new Scene(loginView.getRoot(), 1200, 700);
        stage.setTitle("Dormitory Management System");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
