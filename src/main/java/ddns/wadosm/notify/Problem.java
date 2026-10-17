package ddns.wadosm.notify;

/**
 * What can go wrong in a sync or an export. Passing hiccups are common (Librus at night, a dropped connection), so a
 * problem is announced only after it lasts the given number of runs in a row.
 */
public enum Problem {

    LOGIN("nie można zalogować się do Librusa", "logowanie do Librusa znowu działa", 2),
    PAGE_CHANGED("zmienił się format stron Librusa", "strony Librusa znowu się wczytują", 1),
    FETCH("błąd pobierania z Librusa", "pobieranie z Librusa znowu działa", 3),
    CALENDAR("eksport do Kalendarza Google nie działa", "eksport do Kalendarza Google znowu działa", 3);

    private final String label;
    private final String recoveredLabel;
    private final int failedRunsBeforeNotice;

    Problem(String label, String recoveredLabel, int failedRunsBeforeNotice) {
        this.label = label;
        this.recoveredLabel = recoveredLabel;
        this.failedRunsBeforeNotice = failedRunsBeforeNotice;
    }

    public String label() {
        return label;
    }

    public String recoveredLabel() {
        return recoveredLabel;
    }

    public int failedRunsBeforeNotice() {
        return failedRunsBeforeNotice;
    }

    /**
     * Pages are read only after a login, so while the login fails their problems can be neither seen nor ruled out.
     */
    public boolean needsLogin() {
        return this == PAGE_CHANGED || this == FETCH;
    }
}
