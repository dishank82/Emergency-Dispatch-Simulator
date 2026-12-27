package controller;

import exceptions.InvalidOperationException;

import javax.swing.JTextField;

/**
 * Validation of raw text typed into the forms. It only checks that the text is present and
 * has the right form (a number, a whole number). And Implementation specific rules "fuel must be between
 * 0 and 80" stay in the model classes, whose messages are shown to the user when not followed.
 */


final class InputParser {

    private InputParser() { }

    static String text(JTextField field, String caption) {
        String value = field.getText().trim();
        if (value.isEmpty()) throw new InvalidOperationException(caption + " cannot be empty.");
        return value;
    }

    static double decimal(JTextField field, String caption) {
        String value = text(field, caption);
        try {
            double number = Double.parseDouble(value);
            if (Double.isNaN(number) || Double.isInfinite(number)) throw new NumberFormatException();
            return number;
        } catch (NumberFormatException e) {
            throw new InvalidOperationException(caption + " must be a number (found '" + value + "').");
        }
    }

    static int integer(JTextField field, String caption) {
        String value = text(field, caption);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new InvalidOperationException(caption + " must be a whole number (found '" + value + "').");
        }
    }
}
