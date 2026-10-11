package ddns.wadosm.api;

import ddns.wadosm.librus.client.MessagesClient;
import ddns.wadosm.librus.model.message.Attachment;
import ddns.wadosm.librus.model.message.Message;
import ddns.wadosm.service.DataService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MessagesControllerTest {

    private static final long ID = 1000002;
    private static final int NOT_FOUND = 404;
    private static final LocalDateTime SENT_AT = LocalDateTime.of(2026, 10, 2, 8, 30);

    @Mock
    DataService service;

    @Mock
    MessagesClient messages;

    private MessagesController controller;

    @BeforeEach
    void setUp() {
        controller = new MessagesController(service, messages);
    }

    @Test
    void returns_full_message_of_collected_inbox() {
        when(service.hasMessage(ID)).thenReturn(true);
        when(messages.message(ID)).thenReturn(new Message(ID, "Jan Kowalski", "Nauczyciel", "Zgoda", "Dzień dobry,\n\nw załączeniu…",
                SENT_AT, Optional.empty(), List.of(new Attachment("50000001", "zgoda.pdf")), Optional.of("Usunięte po 30 dniach."), 25));

        MessageDto message = controller.message(ID).body();

        assertThat(message.content()).isEqualTo("Dzień dobry,\n\nw załączeniu…");
        assertThat(message.readAt()).isNull();
        assertThat(message.attachments()).containsExactly(new MessageDto.AttachmentDto("50000001", "zgoda.pdf"));
        assertThat(message.attachmentInfo()).isEqualTo("Usunięte po 30 dniach.");
    }

    @Test
    void does_not_fetch_messages_outside_collected_inbox() {
        when(service.hasMessage(ID)).thenReturn(false);

        assertThat(controller.message(ID).code()).isEqualTo(NOT_FOUND);
        verify(messages, never()).message(anyLong());
    }
}
