package app;

import controller.AppController;
import dispatch.DispatchManager;
import gui.MainFrame;

import javax.swing.SwingUtilities;

/**
 * Entry point of the GUI application (Assignment 3).
 *
 * Builds the model (DispatchManager), the view (MainFrame) and the controller
 * (AppController) on the Swing event-dispatch thread, where all Swing code must run.
 * The Assignment 2 command-line menu is still available as app.ConsoleMain.
 */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                DispatchManager model = new DispatchManager();
                MainFrame view = new MainFrame(model);
                new AppController(model, view);
                view.setVisible(true);
            }
        });
    }
}
