package com.gym;

import com.gym.controller.MainController;
import com.gym.dao.Database;
import com.gym.dao.SettingDao;
import com.gym.util.BackupService;
import com.gym.util.I18n;
import com.gym.util.Theme;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;
import javafx.application.Application;
import javafx.application.HostServices;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

public class App extends Application {

    /** Fixed location so the app finds its data wherever it is started from: %APPDATA%\GymManagement\gym.db */
    public static final Path DATA_FILE = Path.of(
            System.getenv().getOrDefault("APPDATA", System.getProperty("user.home")), "GymManagement", "gym.db");

    @Override
    public void init() throws Exception {
        Files.createDirectories(DATA_FILE.getParent());
        Database.init("jdbc:sqlite:" + DATA_FILE, DEFAULT_BACKUP_DIR);
        SettingDao settings = new SettingDao();
        I18n.setLanguage(settings.get("language", I18n.DEFAULT_LANGUAGE));
        Theme.set(settings.get("theme", Theme.LIGHT));
        try {
            new BackupService(settings, DEFAULT_BACKUP_DIR).runIfDue(LocalDateTime.now());
        } catch (SQLException | IOException e) {
            backupError = e.getMessage(); // e.g. USB key unplugged: never block startup, the Dashboard shows it
        }
    }

    /** Default folder for daily backups (changeable in Settings). Pre-upgrade copies always go here too. */
    public static final Path DEFAULT_BACKUP_DIR = DATA_FILE.getParent().resolve("backups");

    private static String backupError;

    /** Why today's automatic backup failed, or null if it worked or was not due. */
    public static String backupError() {
        return backupError;
    }

    private static HostServices hostServices;

    /** The dumbbell logo in several sizes; Windows picks the best one for the title bar, taskbar and Alt+Tab. */
    public static List<Image> icons() {
        return Stream.of(16, 32, 48, 64, 256)
                .map(size -> new Image(App.class.getResource("icons/logo-" + size + ".png").toExternalForm()))
                .toList();
    }

    /** Opens a web address (e.g. a wa.me WhatsApp link) in the default browser / app. */
    public static void openLink(String url) {
        hostServices.showDocument(url);
    }

    @Override
    public void start(Stage stage) {
        hostServices = getHostServices();
        Scene scene = new Scene(load("login"), 1000, 650);
        Theme.apply(scene);
        stage.setTitle(I18n.t("app.title"));
        stage.getIcons().setAll(icons());
        stage.setScene(scene);
        stage.show();
    }

    /** Called after a successful login. */
    public static void showMain(Stage stage) {
        stage.getScene().setRoot(load("main"));
    }

    /** Rebuilds the main window (e.g. after a language change) and opens {@code view} in it. */
    public static void showMain(Stage stage, String view) {
        FXMLLoader loader = loader("main");
        try {
            stage.getScene().setRoot(loader.load());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load view main", e);
        }
        stage.setTitle(I18n.t("app.title"));
        ((MainController) loader.getController()).open(view);
    }

    /** A loader for view/&lt;view&gt;.fxml with the current language, so FXML can use text="%key". */
    public static FXMLLoader loader(String view) {
        return new FXMLLoader(App.class.getResource("view/" + view + ".fxml"), I18n.bundle());
    }

    /** Called on log out. */
    public static void showLogin(Stage stage) {
        stage.getScene().setRoot(load("login"));
    }

    private static Parent load(String view) {
        try {
            return loader(view).load();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load view " + view, e);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
