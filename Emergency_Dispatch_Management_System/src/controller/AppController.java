package controller;

import dispatch.DispatchManager;
import gui.MainFrame;
import simulation.ActiveResponseRegistry;

import javax.swing.JButton;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * Connects the view (MainFrame) to the model (DispatchManager) by creating one small
 * controller per functional area and letting each attach its own listeners.
 */
public class AppController {

    public AppController(DispatchManager model, MainFrame view) {
        final Feedback feedback = new Feedback(view.getOutput(), view.getChart());

        new UnitFormController(model, view.getUnitForm(), feedback).attach();
        new IncidentFormController(model, view.getIncidentForm(), feedback).attach();
        new ViewController(model, view.getOperations(), feedback).attach();
        // Assignment 4: one registry of running response threads, shared by the controllers that
        // must know about them (start / resolve / load / save).
        ActiveResponseRegistry registry = new ActiveResponseRegistry();
        new DispatchController(model, view.getOperations(), feedback, registry).attach();
        new ResponseSimulationController(model, view.getOperations(), feedback, registry).attach();
        new FileMenuController(model, view, feedback, registry).attach();

        JButton clear = view.getOutput().getClearButton();
        final MainFrame frame = view;
        clear.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent event) { frame.getOutput().clear(); }
        });

        view.getOutput().show("Welcome",
                "Create response units and incidents on the left, then use the buttons on the right "
              + "to inspect, preview, dispatch and resolve. After dispatching an incident, 'Start Response' "
              + "runs its handling in a background thread. File -> Save / Load keeps the state.\n");
        view.getOutput().setStatus("Ready.", false);
    }
}
