package ddns.wadosm.librus.client;

public enum MessagesEndpoint {

    INBOX("/api/inbox/messages");

    private final String path;

    MessagesEndpoint(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }
}
