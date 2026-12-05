package com.gym.util;

import com.gym.model.PaymentDetails;
import javafx.geometry.Insets;
import javafx.print.PageLayout;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.scene.transform.Scale;
import javafx.stage.Window;

/** Prints a payment receipt. Choosing "Microsoft Print to PDF" in the print dialog saves it as a PDF. */
public final class ReceiptPrinter {

    private ReceiptPrinter() {
    }

    /** Returns a message for the user: printed, cancelled, or why it failed. */
    public static String print(PaymentDetails p, Window owner) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            return I18n.t("receipt.noPrinter");
        }
        if (!job.showPrintDialog(owner)) {
            job.cancelJob();
            return I18n.t("receipt.cancelled");
        }
        VBox receipt = layoutReceipt(p);
        PageLayout page = job.getJobSettings().getPageLayout();
        double scale = Math.min(1, Math.min(page.getPrintableWidth() / receipt.getWidth(),
                page.getPrintableHeight() / receipt.getHeight()));
        if (scale < 1) {
            receipt.getTransforms().add(new Scale(scale, scale)); // shrink to fit the paper instead of losing the edges
        }
        boolean ok = job.printPage(page, receipt) && job.endJob();
        return ok ? I18n.t("receipt.sent", p.id()) : I18n.t("receipt.failed");
    }

    /**
     * Builds the receipt and sizes it to fit its content. Public so tests can check nothing is cut off.
     * The explicit resize matters: a node that is not in a window never gets a size on its own,
     * so without it every line printed as "…".
     */
    public static VBox layoutReceipt(PaymentDetails p) {
        VBox receipt = receipt(p);
        new Scene(receipt); // a node needs a scene to get its CSS before printing
        receipt.applyCss();
        receipt.resize(receipt.prefWidth(-1), receipt.prefHeight(-1));
        receipt.layout();
        return receipt;
    }

    private static VBox receipt(PaymentDetails p) {
        GridPane lines = new GridPane();
        lines.setHgap(24);
        lines.setVgap(6);
        String[][] rows = {
                {I18n.t("receipt.no"), "#" + p.id()},
                {I18n.t("field.date"), Forms.dateTime(p.paidAt())},
                {I18n.t("field.member"), p.memberName()},
                {I18n.t("field.plan"), p.planName()},
                {I18n.t("field.amount"), Forms.money(p.amount())},
                {I18n.t("field.method"), I18n.t("method." + p.method())},
        };
        for (int i = 0; i < rows.length; i++) {
            lines.addRow(i, new Label(rows[i][0]), bold(rows[i][1]));
        }

        Label title = bold(I18n.t("app.title").toUpperCase());
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        VBox box = new VBox(14, title, new Label(I18n.t("receipt.title")), lines, new Label(I18n.t("receipt.thanks")));
        box.setPadding(new Insets(30));
        box.setStyle("-fx-background-color: white;");
        return box;
    }

    private static Label bold(String text) {
        Label label = new Label(text);
        label.setStyle("-fx-font-weight: bold;");
        return label;
    }
}
