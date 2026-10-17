package ddns.wadosm.notify;

class InMemoryNotificationStore implements NotificationStore {

    private NotificationState state = NotificationState.NONE;

    @Override
    public NotificationState load() {
        return state;
    }

    @Override
    public void save(NotificationState state) {
        this.state = state;
    }
}
