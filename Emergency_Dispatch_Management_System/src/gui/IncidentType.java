package gui;

/**
 * Incident types offered by the combo box, together with the captions of the type-specific
 * inputs: two text fields (A and B) and one check box. A null caption means "not used".
 */
public enum IncidentType {

    MEDICAL("Medical",               "Patient count",   "Critical patients", null),
    FIRE("Fire",                     "Affected area (sq.m)", null,           "Hazardous material present"),
    INFRASTRUCTURE("Infrastructure", "Affected users",  null,                "Critical service affected"),
    SEARCH("Search",                 "Missing persons", "Search area (sq.km)", null),
    SECURITY("Security",             "Threat level (1-5)", "People at risk", null),
    GENERAL("General",               null,              null,                null);

    private final String label;
    private final String captionA;
    private final String captionB;
    private final String checkCaption;

    IncidentType(String label, String captionA, String captionB, String checkCaption) {
        this.label = label;
        this.captionA = captionA;
        this.captionB = captionB;
        this.checkCaption = checkCaption;
    }

    public String getCaptionA() { return captionA; }
    public String getCaptionB() { return captionB; }
    public String getCheckCaption() { return checkCaption; }

    @Override
    public String toString() { return label; }
}
