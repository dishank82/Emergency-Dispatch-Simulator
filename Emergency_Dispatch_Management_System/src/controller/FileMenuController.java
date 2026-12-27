package controller;

import dispatch.DispatchManager;
import exceptions.InvalidOperationException;
import gui.MainFrame;
import simulation.ActiveResponseRegistry;

import javax.swing.JOptionPane;
import java.io.File;

/**
 * CONTROLLER for File -> Load / Save / Exit. Save and Load call the persistence methods
 * already present in DispatchManager (saveState / loadState). The user enters a file prefix:
 * the default "demo" means demo_units.csv and demo_incidents.csv in the current working
 * directory. The supplied sample_units.csv / sample_incidents.csv files are therefore never
 * overwritten by accident: the prefix has to be typed, and an existing pair of files always
 * has to be confirmed before it is replaced.
 *
 * Assignment 4 policy for active response simulations:
 *   SAVE is allowed at any time. DispatchManager.saveState is synchronized, so the files are a
 *   consistent snapshot; an incident whose simulation is still running is saved as ASSIGNED and its
 *   unit as busy. Threads are never saved - after a later Load, "Start Response" restarts them.
 *   LOAD is REFUSED while any response simulation is running, because loading replaces the
 *   whole model underneath the threads that are about to resolve incidents in it.
 */
public class FileMenuController {

    private static final String DEFAULT_PREFIX = "demo";

    private final DispatchManager model;
    private final MainFrame frame;
    private final Feedback feedback;
    private final ActiveResponseRegistry registry;

    public FileMenuController(DispatchManager model, MainFrame frame, Feedback feedback,
                              ActiveResponseRegistry registry) {
        this.model = model;
        this.frame = frame;
        this.feedback = feedback;
        this.registry = registry;
    }

    public void attach() {
        frame.getSaveItem().addActionListener(new SaveListener());
        frame.getLoadItem().addActionListener(new LoadListener());
        frame.getExitItem().addActionListener(new ExitListener());
    }

    /** Asks for a prefix; returns null when the user cancels the dialog. */
    private String askPrefix(String action) {
        Object answer = JOptionPane.showInputDialog(frame,
                action + " files: <prefix>_units.csv and <prefix>_incidents.csv\n"
                        + "(in the folder the program was started from)\nFile prefix:",
                action + " state", JOptionPane.QUESTION_MESSAGE, null, null, DEFAULT_PREFIX);
        return answer == null ? null : answer.toString().trim();
    }

    /** True when the user agrees to replace the two files of this prefix. */
    private boolean confirmOverwrite(String prefix) {
        File unitFile = new File(prefix + "_units.csv");
        File incidentFile = new File(prefix + "_incidents.csv");
        if (!unitFile.exists() && !incidentFile.exists()) return true;

        StringBuilder existing = new StringBuilder();
        if (unitFile.exists()) existing.append("   ").append(unitFile.getPath()).append('\n');
        if (incidentFile.exists()) existing.append("   ").append(incidentFile.getPath()).append('\n');

        int answer = JOptionPane.showConfirmDialog(frame,
                "These files already exist and will be overwritten:\n" + existing
                        + "\nSave \"" + prefix + "\" anyway?",
                "Confirm save", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return answer == JOptionPane.YES_OPTION;
    }

    /** True when the user agrees to replace the state that is currently in the model. */
    private boolean confirmLoad() {
        int units = model.getUnitCount();
        int incidents = model.getIncidentCount();
        if (units == 0 && incidents == 0) return true;      // nothing to lose

        int answer = JOptionPane.showConfirmDialog(frame,
                "The current state (" + units + " response unit(s), " + incidents + " incident(s))\n"
                        + "will be replaced by the loaded files.\n\nLoad now?",
                "Confirm load", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        return answer == JOptionPane.YES_OPTION;
    }

    private class SaveListener extends SafeAction {
        SaveListener() { super(feedback); }

        @Override
        void perform() {
            String prefix = askPrefix("Save");
            if (prefix == null) return;
            if (!confirmOverwrite(prefix)) {
                feedback.result("Save", "Save cancelled: the existing files were left unchanged.\n",
                        "Save cancelled for \"" + prefix + "\".");
                return;
            }
            String message = model.saveState(prefix);
            if (registry.hasActive())
                message += "\nNote: response simulation(s) still running for " + registry.activeIncidentIds()
                        + "; those incidents were saved as ASSIGNED (threads are not saved).";
            feedback.result("Save", message + "\n", "Saved " + prefix + "_units.csv and " + prefix + "_incidents.csv.");
        }
    }

    private class LoadListener extends SafeAction {
        LoadListener() { super(feedback); }

        @Override
        void perform() {
            if (registry.hasActive())
                throw new InvalidOperationException("Cannot load while " + registry.activeCount()
                        + " response simulation(s) are running (" + registry.activeIncidentIds()
                        + "). Wait until they finish, then load again.");
            String prefix = askPrefix("Load");
            if (prefix == null) return;
            if (!confirmLoad()) {
                feedback.result("Load", "Load cancelled: the current state was left unchanged.\n",
                        "Load cancelled for \"" + prefix + "\".");
                return;
            }
            String message = model.loadState(prefix);
            feedback.stateChanged();                  // the loaded state replaced the old one
            feedback.result("Load", message + "\n\n----- LOADED INCIDENTS -----" + model.getIncidentsListing()
                    + "\n----- LOADED RESPONSE UNITS -----" + model.getUnitsListing(),
                    "Loaded " + model.getUnitCount() + " unit(s), " + model.getIncidentCount() + " incident(s) from \"" + prefix + "\".");
        }
    }

    private class ExitListener extends SafeAction {
        ExitListener() { super(feedback); }

        @Override
        void perform() { System.exit(0); }
    }
}
