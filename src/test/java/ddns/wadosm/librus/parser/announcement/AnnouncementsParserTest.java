package ddns.wadosm.librus.parser.announcement;

import ddns.wadosm.librus.RawResponses;
import ddns.wadosm.librus.model.announcement.Announcement;
import ddns.wadosm.librus.model.announcement.Announcements;
import ddns.wadosm.librus.parser.LibrusContentException;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Slf4j
class AnnouncementsParserTest {

    private final AnnouncementsParser parser = new AnnouncementsParser();
    private final Announcements board = parser.parse(RawResponses.read("ogloszenia/2026-10.html"));

    @Test
    void logs_all_entries() {
        log.info("{} announcements:\n{}", board.announcements().size(), board.announcements().stream()
                .map(Announcement::toString)
                .collect(Collectors.joining("\n")));

        assertThat(board.announcements()).isNotEmpty();
    }

    @Test
    void parses_all_announcements_in_page_order() {
        assertThat(board.announcements())
                .extracting(Announcement::publishedOn)
                .containsExactly(
                        LocalDate.of(2026, 10, 9),
                        LocalDate.of(2026, 10, 7),
                        LocalDate.of(2026, 10, 5),
                        LocalDate.of(2026, 9, 29),
                        LocalDate.of(2026, 5, 28));
    }

    @Test
    void keeps_line_breaks_and_blank_lines_of_content() {
        assertThat(board.announcements().getFirst()).isEqualTo(new Announcement(
                "List do Rodziców w sprawie bezpieczeństwa",
                "Jan Kowalski",
                LocalDate.of(2026, 10, 9),
                """
                        Szanowni Państwo,
                        Drodzy Rodzice,

                        bezpieczeństwo uczniów i pracowników szkoły jest dla nas priorytetem – prosimy o rozmowy z dziećmi.
                        W najbliższych dniach w szkole będą dostępni psycholodzy.

                        Jan Kowalski
                        Dyrektor szkoły"""));
    }

    @Test
    void keeps_quotes_in_title() {
        assertThat(board.announcements().get(1).title()).isEqualTo(",,Jesienne wersy'' - szkolny konkurs recytatorski.");
    }

    @Test
    void keeps_urls_as_text() {
        assertThat(board.announcements().get(3).content()).contains("https://example.org/stolowka/jadlospis");
    }

    @Test
    void parses_single_line_content() {
        assertThat(board.announcements().getLast().content())
                .isEqualTo("Koło matematyczne dla klas 1-3 prowadzone przez p. Annę Nowak dnia 01 czerwca 2026 jest odwołane.");
    }

    @Test
    void parses_empty_board() {
        String emptyBoard = """
                <div class="container static"><h2 class="inside">Ogłoszenia - Tablica ogłoszeń</h2>
                    <div class="container-background"></div>
                </div>""";

        assertThat(parser.parse(emptyBoard).announcements()).isEmpty();
    }

    @Test
    void fails_on_page_without_board() {
        assertThatThrownBy(() -> parser.parse("<div class=\"container static\"><h2 class=\"inside\">Brak dostępu</h2></div>"))
                .isInstanceOf(LibrusContentException.class);
    }
}
