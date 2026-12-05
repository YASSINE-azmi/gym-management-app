package com.gym.util;

import com.gym.App;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.stage.Stage;
import javafx.stage.Window;

public final class Dialogs {

    private Dialogs() {
    }

    /**
     * Shows view/&lt;view&gt;.fxml in a modal OK/Cancel dialog.
     * {@code setup} receives the view's controller before showing; {@code onOk} validates and saves,
     * and the dialog only closes when it returns true. Returns true if the user confirmed and the save succeeded.
     */
    public static <C> boolean show(Window owner, String title, String view, Consumer<C> setup, Predicate<C> onOk) {
        ButtonType ok = button("button.ok", ButtonData.OK_DONE);
        FXMLLoader loader = App.loader(view);
        Dialog<ButtonType> dialog = build(owner, title, loader, ok, button("button.cancel", ButtonData.CANCEL_CLOSE));
        C controller = loader.getController();
        setup.accept(controller);
        dialog.getDialogPane().lookupButton(ok).addEventFilter(ActionEvent.ACTION, e -> {
            if (!onOk.test(controller)) {
                e.consume(); // keep the dialog open so the user can fix the error
            }
        });
        return dialog.showAndWait().orElse(null) == ok;
    }

    /** Shows view/&lt;view&gt;.fxml read-only, with a single Close button. */
    public static <C> void view(Window owner, String title, String view, Consumer<C> setup) {
        FXMLLoader loader = App.loader(view);
        Dialog<ButtonType> dialog = build(owner, title, loader, button("button.close", ButtonData.CANCEL_CLOSE));
        setup.accept(loader.getController());
        dialog.showAndWait();
    }

    public static boolean confirm(String message) {
        ButtonType yes = button("button.yes", ButtonData.YES);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, yes, button("button.no", ButtonData.NO));
        alert.setHeaderText(null);
        alert.setTitle(I18n.t("app.title"));
        alert.getDialogPane().getStylesheets().setAll(Theme.stylesheets());
        ((Stage) alert.getDialogPane().getScene().getWindow()).getIcons().setAll(App.icons()); // no owner window to inherit it from
        return alert.showAndWait().orElse(null) == yes;
    }

    public static void info(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, button("button.ok", ButtonData.OK_DONE));
        alert.setHeaderText(null);
        alert.setTitle(I18n.t("app.title"));
        alert.getDialogPane().getStylesheets().setAll(Theme.stylesheets());
        ((Stage) alert.getDialogPane().getScene().getWindow()).getIcons().setAll(App.icons()); // no owner window to inherit it from
        alert.showAndWait();
    }

    /** JavaFX's built-in OK/Cancel/Yes/No follow the Windows language, so buttons get their text from I18n. */
    private static ButtonType button(String key, ButtonData data) {
        return new ButtonType(I18n.t(key), data);
    }

    private static Dialog<ButtonType> build(Window owner, String title, FXMLLoader loader, ButtonType... buttons) {
        Dialog<ButtonType> dialog = new Dialog<>();
        try {
            dialog.getDialogPane().setContent(loader.load());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load " + loader.getLocation(), e);
        }
        dialog.initOwner(owner);
        dialog.setTitle(title);
        dialog.setResizable(true);
        dialog.getDialogPane().getButtonTypes().addAll(buttons);
        dialog.getDialogPane().getStylesheets().addAll(owner.getScene().getStylesheets());
        return dialog;
    }
}
