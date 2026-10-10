package ddns.wadosm.librus.model.message;

import java.util.List;

/**
 * @param total number of messages in the whole inbox, not on this page
 */
public record InboxPage(int page, int total, List<MessageSummary> messages) {
}
