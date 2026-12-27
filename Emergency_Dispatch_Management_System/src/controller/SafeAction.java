package controller;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * Base class for button and menu listeners. Subclasses implement {@link #perform()}; any
 * recoverable error thrown by the model (or by input validation) is caught here and shown
 * in the GUI, so a bad input can never terminate the application.
 */
abstract class SafeAction implements ActionListener {

    private final Feedback feedback;

    SafeAction(Feedback feedback) { this.feedback = feedback; }

    @Override
    public final void actionPerformed(ActionEvent event) {
        try {
            perform();
        } catch (RuntimeException e) {
            feedback.error(e);
        }
    }

    abstract void perform();
}
