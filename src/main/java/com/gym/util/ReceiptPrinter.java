package com.gym.util;

import com.gym.App;
import com.gym.model.PaymentDetails;
import java.time.LocalDateTime;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.stage.Window;

/**
 * Full-page A4 payment receipt: header with logo, who paid, for which subscription, the payment line,
 * totals as of this payment, signature area. Always printed black/blue on white, whatever the app theme.
 */
public final class ReceiptPrinter {

    /** A4 portrait (595 x 842 pt) minus 0.75 inch margins: the size used when no printer is involved (tests). */
    public static final double A4_WIDTH = 595.28 - 108;
    public static final double A4_HEIGHT = 841.89 - 108;

    private static final String ACCENT = "#1e88e5";
    private static final String DARK = "#263238";
    private static final String GREY = "#607d8b";
    private static final String LINE = "#cfd8dc";
    private static final String FONT = "Segoe UI";

    private ReceiptPrinter() {
    }

    /** Shows the print dialog and prints the receipt on one A4 page. Returns a message for the user. */
    public static String print(PaymentDetails p, Window owner) {
        return Printing.printA4(page -> layoutReceipt(p, page.getPrintableWidth(), page.getPrintableHeight()),
                owner, I18n.t("receipt.sent", number(p)));
    }

    /** The receipt laid out on an A4 page. Public so tests can check nothing is cut off. */
    public static VBox layoutReceipt(PaymentDetails p) {
        return layoutReceipt(p, A4_WIDTH, A4_HEIGHT);
    }

    public static VBox layoutReceipt(PaymentDetails p, double width, double height) {
        VBox page = receipt(p, width);
        page.setMinSize(width, height);
        page.setPrefSize(width, height);
        page.setMaxSize(width, height);
        return Printing.layOut(page);
    }

    public static String number(PaymentDetails p) {
        return "R-%06d".formatted(p.id());
    }

    private static VBox receipt(PaymentDetails p, double width) {
        // ---- header: logo + gym name | title, number, date
        ImageView logo = new ImageView(new Image(App.class.getResource("icons/logo-128.png").toExternalForm()));
        logo.setFitWidth(54);
        logo.setFitHeight(54);
        Text gym = text(I18n.t("app.title"), 20, FontWeight.BOLD, DARK, width * 0.45);
        HBox brand = new HBox(12, logo, gym);
        brand.setAlignment(Pos.CENTER_LEFT);

        VBox heading = new VBox(3,
                label(I18n.t("receipt.title").toUpperCase(), 17, FontWeight.BOLD, ACCENT),
                label(I18n.t("receipt.number", number(p)), 11, FontWeight.BOLD, DARK),
                label(I18n.t("receipt.date", Forms.dateTime(p.paidAt())), 11, FontWeight.NORMAL, GREY));
        heading.setAlignment(Pos.TOP_RIGHT);

        HBox header = new HBox(16, brand, grow(), heading);
        header.setAlignment(Pos.CENTER_LEFT);

        // ---- who paid / for what
        VBox from = block(I18n.t("receipt.receivedFrom"),
                text(p.memberName(), 14, FontWeight.BOLD, DARK, width / 2 - 40),
                label(I18n.t("receipt.code", MemberCode.of(p.memberId())), 11, FontWeight.NORMAL, DARK),
                label(I18n.t("receipt.phone", p.memberPhone()), 11, FontWeight.NORMAL, DARK));
        VBox sub = block(I18n.t("receipt.subscription"),
                text(p.planName(), 14, FontWeight.BOLD, DARK, width / 2 - 40),
                label(I18n.t("receipt.period", p.startDate(), p.endDate()), 11, FontWeight.NORMAL, DARK));
        HBox parties = new HBox(16, from, sub);
        HBox.setHgrow(from, Priority.ALWAYS);
        HBox.setHgrow(sub, Priority.ALWAYS);
        from.setMaxWidth(Double.MAX_VALUE);
        sub.setMaxWidth(Double.MAX_VALUE);

        // ---- payment line
        GridPane table = new GridPane();
        table.getColumnConstraints().addAll(column(58, HPos.LEFT), column(20, HPos.LEFT), column(22, HPos.RIGHT));
        table.addRow(0, headerCell(I18n.t("receipt.description"), Pos.CENTER_LEFT),
                headerCell(I18n.t("field.method"), Pos.CENTER_LEFT),
                headerCell(I18n.t("field.amount"), Pos.CENTER_RIGHT));
        table.addRow(1,
                cell(text(I18n.t("receipt.line", p.planName(), p.startDate(), p.endDate()), 12, FontWeight.NORMAL, DARK,
                        width * 0.58 - 20), Pos.CENTER_LEFT),
                cell(label(I18n.t("method." + p.method()), 12, FontWeight.NORMAL, DARK), Pos.CENTER_LEFT),
                cell(label(Forms.money(p.amount()), 12, FontWeight.BOLD, DARK), Pos.CENTER_RIGHT));

        // ---- totals as of this payment
        double remaining = p.remainingAfter();
        GridPane totals = new GridPane();
        totals.setHgap(24);
        totals.setVgap(6);
        totals.getColumnConstraints().addAll(new ColumnConstraints(), column(-1, HPos.RIGHT));
        totals.addRow(0, label(I18n.t("receipt.subPrice"), 12, FontWeight.NORMAL, GREY),
                label(Forms.money(p.subscriptionPrice()), 12, FontWeight.NORMAL, DARK));
        totals.addRow(1, label(I18n.t("receipt.thisPayment"), 12, FontWeight.NORMAL, GREY),
                label(Forms.money(p.amount()), 12, FontWeight.NORMAL, DARK));
        totals.addRow(2, label(I18n.t("receipt.paidToDate"), 12, FontWeight.NORMAL, GREY),
                label(Forms.money(p.paidToDate()), 12, FontWeight.NORMAL, DARK));
        totals.addRow(3, label(I18n.t("receipt.remaining"), 14, FontWeight.BOLD, DARK),
                label(Forms.money(remaining), 14, FontWeight.BOLD, remaining > 0 ? "#c62828" : DARK));
        totals.setPadding(new Insets(12, 14, 12, 14));
        totals.setStyle("-fx-border-color: " + LINE + "; -fx-border-radius: 6; -fx-background-color: #f7f9fa;"
                + " -fx-background-radius: 6;");

        VBox totalsColumn = new VBox(10, totals);
        totalsColumn.setAlignment(Pos.TOP_RIGHT);
        if (remaining <= 0) {
            Label paid = label(I18n.t("receipt.paidInFull"), 13, FontWeight.BOLD, "#2e7d32");
            paid.setPadding(new Insets(4, 14, 4, 14));
            paid.setStyle(paid.getStyle() + " -fx-border-color: #2e7d32; -fx-border-width: 2; -fx-border-radius: 4;");
            totalsColumn.getChildren().add(paid);
        }
        HBox totalsRow = new HBox(grow(), totalsColumn);

        // ---- footer: thanks, signature, generated note
        Text thanks = text(I18n.t("receipt.thanks"), 13, FontWeight.NORMAL, DARK, width);
        thanks.setFont(Font.font(FONT, FontWeight.NORMAL, FontPosture.ITALIC, 13));
        thanks.setTextAlignment(TextAlignment.CENTER);
        HBox thanksRow = new HBox(thanks);
        thanksRow.setAlignment(Pos.CENTER);

        Region signLine = new Region();
        signLine.setPrefSize(200, 1);
        signLine.setMaxHeight(1);
        signLine.setStyle("-fx-background-color: " + GREY + ";");
        VBox signature = new VBox(6, signLine, label(I18n.t("receipt.signature"), 10, FontWeight.NORMAL, GREY));
        signature.setAlignment(Pos.CENTER);
        HBox signatureRow = new HBox(grow(), signature);

        Label generated = label(I18n.t("receipt.generated", Forms.dateTime(LocalDateTime.now()), I18n.t("app.title")),
                9, FontWeight.NORMAL, GREY);
        HBox generatedRow = new HBox(generated);
        generatedRow.setAlignment(Pos.CENTER);

        Region push = new Region();
        VBox.setVgrow(push, Priority.ALWAYS); // footer sits at the bottom of the A4 page

        VBox page = new VBox(18, header, rule(ACCENT, 3), parties, table, totalsRow, push,
                thanksRow, signatureRow, rule(LINE, 1), generatedRow);
        page.setStyle("-fx-background-color: white;");
        return page;
    }

    private static VBox block(String title, Node... lines) {
        VBox box = new VBox(4, label(title.toUpperCase(), 10, FontWeight.BOLD, GREY));
        box.getChildren().addAll(lines);
        box.setPadding(new Insets(10, 12, 10, 12));
        box.setStyle("-fx-border-color: " + LINE + "; -fx-border-radius: 6;");
        return box;
    }

    private static HBox headerCell(String text, Pos alignment) {
        HBox cell = cell(label(text.toUpperCase(), 10, FontWeight.BOLD, DARK), alignment);
        cell.setStyle("-fx-background-color: #eceff1;");
        return cell;
    }

    private static HBox cell(Node content, Pos alignment) {
        HBox cell = new HBox(content);
        cell.setAlignment(alignment);
        cell.setPadding(new Insets(8, 10, 8, 10));
        cell.setMaxWidth(Double.MAX_VALUE);
        cell.setStyle("-fx-border-color: transparent transparent " + LINE + " transparent;");
        return cell;
    }

    private static ColumnConstraints column(double percent, HPos align) {
        ColumnConstraints c = new ColumnConstraints();
        if (percent > 0) {
            c.setPercentWidth(percent);
        }
        c.setHalignment(align);
        return c;
    }

    private static Region rule(String color, double thickness) {
        Region r = new Region();
        r.setMinHeight(thickness);
        r.setMaxHeight(thickness);
        r.setStyle("-fx-background-color: " + color + ";");
        return r;
    }

    private static Region grow() {
        Region r = new Region();
        HBox.setHgrow(r, Priority.ALWAYS);
        return r;
    }

    /** Short, fixed texts. */
    private static Label label(String s, double size, FontWeight weight, String color) {
        Label l = new Label(s);
        l.setFont(Font.font(FONT, weight, size));
        l.setStyle("-fx-text-fill: " + color + ";");
        l.setMinWidth(Region.USE_PREF_SIZE); // never shortened with "…"
        return l;
    }

    /** Free texts (names, plan, gym): wrap onto more lines instead of being cut. */
    private static Text text(String s, double size, FontWeight weight, String color, double wrapWidth) {
        Text t = new Text(s);
        t.setFont(Font.font(FONT, weight, size));
        t.setStyle("-fx-fill: " + color + ";");
        t.setWrappingWidth(wrapWidth);
        return t;
    }
}
