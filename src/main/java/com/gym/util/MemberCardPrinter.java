package com.gym.util;

import com.gym.model.Member;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.stage.Window;

/** Prints a member card (name, code, QR code) to scan at check-in. Credit-card proportions. */
public final class MemberCardPrinter {

    private static final int QR_SIZE = 150;

    private MemberCardPrinter() {
    }

    public static String print(Member m, Window owner) {
        return Printing.print(layoutCard(m), owner, I18n.t("card.sent", m.fullName()));
    }

    /** Builds the card at its natural size. Public so tests can check nothing is cut off. */
    public static HBox layoutCard(Member m) {
        String code = MemberCode.of(m.id());

        // Text (not Label) for names: a long gym or member name wraps instead of being cut with "…"
        Text gym = text(I18n.t("app.title").toUpperCase(), 11, FontWeight.BOLD);
        Text name = text(m.fullName(), 17, FontWeight.BOLD);
        Label codeLabel = new Label(code);
        codeLabel.setFont(Font.font("Consolas", FontWeight.BOLD, 18));
        Label caption = new Label(I18n.t("card.caption"));
        caption.setFont(Font.font(10));

        VBox left = new VBox(8, gym, name, codeLabel, caption);
        left.setPrefWidth(170);

        ImageView qr = new ImageView(QrCode.image(code, QR_SIZE));
        HBox card = new HBox(14, left, qr);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setPadding(new Insets(16));
        card.setStyle("-fx-background-color: white; -fx-border-color: #9e9e9e; -fx-border-radius: 10;"
                + " -fx-background-radius: 10;"); // printed: always black on white, whatever the app theme
        return Printing.layOut(card);
    }

    private static Text text(String s, double size, FontWeight weight) {
        Text t = new Text(s);
        t.setFont(Font.font("Segoe UI", weight, size));
        t.setWrappingWidth(170);
        return t;
    }
}
