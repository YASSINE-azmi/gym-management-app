package com.gym.util;

import com.gym.App;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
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
        FXMLLoader loader = new FXMLLoader(App.class.getResource("view/" + view + ".fxml"));
        Parent content;
        try {
            content = loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot load view " + view, e);
        }
        C controller = loader.getController();
        setup.accept(controller);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(title);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.getDialogPane().getStylesheets().addAll(owner.getScene().getStylesheets());
        dialog.getDialogPane().lookupButton(ButtonType.OK).addEventFilter(ActionEvent.ACTION, e -> {
            if (!onOk.test(controller)) {
                e.consume(); // keep the dialog open so the user can fix the error
            }
        });
        return dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    public static boolean confirm(String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
        alert.setHeaderText(null);
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    public static void info(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
