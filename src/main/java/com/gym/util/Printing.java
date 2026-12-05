package com.gym.util;

import javafx.print.PageLayout;
import javafx.print.PrinterJob;
import javafx.scene.Scene;
import javafx.scene.layout.Region;
import javafx.scene.transform.Scale;
import javafx.stage.Window;

/** Shared printing steps for receipts and member cards. */
public final class Printing {

    private Printing() {
    }

    /**
     * Gives an off-screen node its CSS and its natural size. Without the explicit resize, a node that is not
     * in a window has no size and every text prints as "…".
     */
    public static <T extends Region> T layOut(T node) {
        new Scene(node);
        node.applyCss();
        node.resize(node.prefWidth(-1), node.prefHeight(-1));
        node.layout();
        return node;
    }

    /**
     * Shows the print dialog and prints {@code node} (already laid out) on one page, shrunk to fit if needed.
     * Choosing "Microsoft Print to PDF" saves it as a PDF. Returns a message for the user.
     */
    public static String print(Region node, Window owner, String sentMessage) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            return I18n.t("receipt.noPrinter");
        }
        if (!job.showPrintDialog(owner)) {
            job.cancelJob();
            return I18n.t("receipt.cancelled");
        }
        PageLayout page = job.getJobSettings().getPageLayout();
        double scale = Math.min(1, Math.min(page.getPrintableWidth() / node.getWidth(),
                page.getPrintableHeight() / node.getHeight()));
        if (scale < 1) {
            node.getTransforms().add(new Scale(scale, scale)); // shrink to fit the paper instead of losing the edges
        }
        boolean ok = job.printPage(page, node) && job.endJob();
        return ok ? sentMessage : I18n.t("receipt.failed");
    }
}
