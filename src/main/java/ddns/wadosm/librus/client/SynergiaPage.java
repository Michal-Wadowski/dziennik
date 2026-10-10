package ddns.wadosm.librus.client;

public enum SynergiaPage {

    SCHEDULE("/terminarz"),
    ATTENDANCE("/przegladaj_nb/uczen"),
    ANNOUNCEMENTS("/ogloszenia"),
    GRADES("/przegladaj_oceny/uczen");

    private final String path;

    SynergiaPage(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }
}
