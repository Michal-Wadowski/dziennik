package ddns.wadosm.librus.client;

import ddns.wadosm.librus.connector.LibrusConnector;
import ddns.wadosm.librus.model.message.InboxPage;
import ddns.wadosm.librus.model.message.Message;
import ddns.wadosm.librus.model.message.MessageSummary;
import ddns.wadosm.librus.parser.message.InboxParser;
import ddns.wadosm.librus.parser.message.MessageParser;
import jakarta.inject.Singleton;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import static ddns.wadosm.librus.client.MessagesEndpoint.INBOX;

/**
 * Typed access to the messages service (wiadomosci.librus.pl), a JSON API.
 * Listing the inbox does not open messages; {@link #message(long)} opens one and may mark it as read if unread.
 */
@Singleton
@RequiredArgsConstructor
public class MessagesClient {

    private static final int FIRST_PAGE = 1;
    private static final int PAGE_SIZE = 50;

    private final LibrusConnector connector;
    private final InboxParser inboxParser;
    private final MessageParser messageParser;

    public InboxPage inbox(int page, int limit) {
        return inboxParser.parse(connector.fetchMessages(INBOX.path() + "?page=" + page + "&limit=" + limit), page);
    }

    // Stops at an empty page too, in case the total changes while paging
    public List<MessageSummary> allInbox() {
        List<MessageSummary> messages = new ArrayList<>();
        InboxPage page = inbox(FIRST_PAGE, PAGE_SIZE);
        messages.addAll(page.messages());
        while (!page.messages().isEmpty() && messages.size() < page.total()) {
            page = inbox(page.page() + 1, PAGE_SIZE);
            messages.addAll(page.messages());
        }
        return messages;
    }

    public Message message(long id) {
        return messageParser.parse(connector.fetchMessages(INBOX.path() + "/" + id));
    }
}
