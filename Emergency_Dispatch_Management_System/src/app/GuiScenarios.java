package app;

import controller.AppController;
import dispatch.DispatchManager;
import gui.MainFrame;
import gui.OperationsPanel;

import javax.swing.SwingUtilities;
import java.awt.Container;
import java.awt.Component;
import java.awt.GraphicsEnvironment;
import javax.swing.JLabel;

/**
 * Automated checks of the REAL Swing window (Assignment 4): the Start Response button, GUI
 * responsiveness, duplicate / OPEN / manual-resolve rejection, the refused Load while a
 * simulation runs, and the progress log surviving ordinary view buttons.
 *
 * Needs a display (on a headless machine it prints SKIPPED). Run from the project root so that
 * sample_units.csv / sample_incidents.csv are found:
 *       java -cp out app.GuiScenarios        (about 9 seconds)
 * Linux without a display:   xvfb-run -a java -cp out app.GuiScenarios
 */
public class GuiScenarios {

    private static MainFrame view;
    private static DispatchManager model;
    private static int passed = 0, failed = 0;

    private static void check(String name, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println("  " + (ok ? "PASS  " : "FAIL  ") + name);
    }

    private static void onEdt(Runnable r) throws Exception { SwingUtilities.invokeAndWait(r); }

    private static String display() throws Exception {
        final String[] s = { "" };
        onEdt(() -> s[0] = view.getOutput().getText());
        return s[0];
    }

    private static String activeLabel(Container c) {
        for (Component x : c.getComponents()) {
            if (x instanceof JLabel && ((JLabel) x).getText().startsWith("Active responses"))
                return ((JLabel) x).getText();
            if (x instanceof Container) {
                String r = activeLabel((Container) x);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static String label() throws Exception {
        final String[] s = { "" };
        onEdt(() -> s[0] = activeLabel(view.getOperations()));
        return s[0];
    }

    /** Types the ID, presses the button on the EDT, returns how many ms the click took. */
    private static long click(String id, javax.swing.JButton b) throws Exception {
        long t0 = System.nanoTime();
        onEdt(() -> { view.getOperations().getIncidentIdField().setText(id); b.doClick(0); });
        return (System.nanoTime() - t0) / 1_000_000;
    }

    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("GuiScenarios SKIPPED: no display available (try: xvfb-run -a java -cp out app.GuiScenarios)");
            return;
        }
        onEdt(() -> {
            model = new DispatchManager();
            view = new MainFrame(model);
            new AppController(model, view);
            view.setVisible(true);
        });
        System.out.println("=== Assignment 4 GUI scenarios ===");
        model.loadState("sample");                       // I01 -> U01 and I05 -> S01 are ASSIGNED
        OperationsPanel ops = view.getOperations();

        System.out.println("G1  OPEN incident rejected");
        click("I02", ops.getStartResponseButton());
        check("OPEN incident I02 rejected with a message", display().contains("ASSIGNED"));
        check("nothing is reported as active", label().contains("none"));

        System.out.println("G2  two overlapping responses, GUI stays usable");
        long a = click("I01", ops.getStartResponseButton());
        Thread.sleep(400);
        long b = click("I05", ops.getStartResponseButton());
        check("Start Response returns immediately (" + a + " ms, " + b + " ms)", a < 500 && b < 500);
        Thread.sleep(200);
        check("label shows two active responses: " + label(), label().contains("(2)"));
        long t0 = System.nanoTime();
        onEdt(() -> ops.getAllUnitsButton().doClick(0));
        long viewMs = (System.nanoTime() - t0) / 1_000_000;
        check("All Units works during the simulations (" + viewMs + " ms)", viewMs < 500);
        check("progress lines survive the view button (RESPONSE ACTIVITY section)",
                display().contains("RESPONSE ACTIVITY") && display().contains("is being handled"));
        onEdt(() -> ops.getReportButton().doClick(0));
        check("System Report works during the simulations", display().contains("REPORT") || display().toLowerCase().contains("report"));

        System.out.println("G3  duplicate, manual resolve and Load while running");
        click("I01", ops.getStartResponseButton());
        check("duplicate Start Response rejected", display().contains("already running"));
        click("I01", ops.getResolveButton());
        check("manual Resolve refused while the thread runs", display().contains("being handled by a running"));
        onEdt(() -> view.getLoadItem().doClick(0));
        check("File -> Load refused while simulations run", display().contains("Cannot load while"));

        System.out.println("G4  completion");
        Thread.sleep(6000);
        check("I01 RESOLVED", model.findIncident("I01").isResolved());
        check("I05 RESOLVED", model.findIncident("I05").isResolved());
        check("U01 and S01 available again", model.findUnit("U01").isAvailable() && model.findUnit("S01").isAvailable());
        check("completed incidents incremented", model.findUnit("U01").getCompletedIncidents() == 1);
        check("label shows none again: " + label(), label().contains("none"));
        check("display reports 'Incident I01 resolved.'", display().contains("Incident I01 resolved."));
        click("I01", ops.getStartResponseButton());
        check("a RESOLVED incident cannot be started again", display().contains("RESOLVED"));
        click("ZZZ", ops.getStartResponseButton());
        check("unknown incident rejected", display().contains("not found"));

        System.out.println("\nResult: " + passed + " passed, " + failed + " failed.");
        System.exit(failed == 0 ? 0 : 1);
    }
}
