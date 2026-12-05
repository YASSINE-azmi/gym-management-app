package com.gym.util;

import java.util.function.Function;
import javafx.print.PageLayout;
import javafx.print.PageOrientation;
import javafx.print.Paper;
import javafx.print.Printer;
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
     * Shows the print dialog, then prints one full A4 portrait page on the chosen printer. {@code build} gets that
     * printer's A4 page (its printable area depends on the printer's margins) and returns the page content sized to it.
     */
    public static String printA4(Function<PageLayout, Region> build, Window owner, String sentMessage) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            return I18n.t("receipt.noPrinter");
        }
        if (!job.showPrintDialog(owner)) {
            job.cancelJob();
            return I18n.t("receipt.cancelled");
        }
        // after the dialog: the user may have picked another printer
        PageLayout a4 = job.getPrinter().createPageLayout(Paper.A4, PageOrientation.PORTRAIT, Printer.MarginType.DEFAULT);
        job.getJobSettings().setPageLayout(a4);
        boolean ok = job.printPage(a4, build.apply(a4)) && job.endJob();
        return ok ? sentMessage : I18n.t("receipt.failed");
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
