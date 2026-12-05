package com.gym.util;

import com.gym.model.PaymentDetails;
import javafx.geometry.Insets;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/** Prints a payment receipt. Choosing "Microsoft Print to PDF" in the print dialog saves it as a PDF. */
public final class ReceiptPrinter {

    private ReceiptPrinter() {
    }

    /** Returns a message for the user: printed, cancelled, or why it failed. */
    public static String print(PaymentDetails p, Window owner) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            return "No printer found. Install a printer or enable \"Microsoft Print to PDF\" in Windows.";
        }
        if (!job.showPrintDialog(owner)) {
            job.cancelJob();
            return "Printing cancelled.";
        }
        VBox receipt = receipt(p);
        new Scene(receipt); // a node needs a scene to get its CSS and layout before printing
        receipt.applyCss();
        receipt.layout();
        boolean ok = job.printPage(receipt) && job.endJob();
        return ok ? "Receipt #" + p.id() + " sent to the printer." : "Printing failed.";
    }

    private static VBox receipt(PaymentDetails p) {
        GridPane lines = new GridPane();
        lines.setHgap(24);
        lines.setVgap(6);
        String[][] rows = {
                {"Receipt no.", "#" + p.id()},
                {"Date", Forms.dateTime(p.paidAt())},
                {"Member", p.memberName()},
                {"Plan", p.planName()},
                {"Amount", Forms.money(p.amount())},
                {"Method", p.method()},
        };
        for (int i = 0; i < rows.length; i++) {
            lines.addRow(i, new Label(rows[i][0]), bold(rows[i][1]));
        }

        Label title = bold("GYM MANAGEMENT");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        VBox box = new VBox(14, title, new Label("Payment receipt"), lines, new Label("Thank you!"));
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
