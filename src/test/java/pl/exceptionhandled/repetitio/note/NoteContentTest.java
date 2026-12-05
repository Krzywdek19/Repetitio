package pl.exceptionhandled.repetitio.note;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import pl.exceptionhandled.repetitio.note.domain.NoteContent;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NoteContentTest {
    @Test
    void shouldPreservePlainTextAndSupportedMarks() {
        var content = new NoteContent(Map.of("type", "doc", "content", List.of(Map.of("type", "paragraph",
                "content", List.of(Map.of("type", "text", "text", "<script> is plain text",
                        "marks", List.of(Map.of("type", "bold"))))))));
        assertThat(content.searchText()).contains("<script> is plain text");
        assertThatThrownBy(() -> content.document().put("html", "unsafe")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void shouldRejectHtmlLinksUnknownFieldsAndOversizedContent() {
        for (Map<String, Object> node : List.<Map<String, Object>>of(
                Map.of("type", "html", "html", "<script>alert(1)</script>"),
                Map.of("type", "paragraph", "attrs", Map.of("onclick", "alert(1)")),
                Map.of("type", "paragraph", "content", List.of(Map.of("type", "text", "text", "x".repeat(100001)))),
                Map.of("type", "paragraph", "content", List.of(Map.of("type", "text", "text", "x",
                        "marks", List.of(Map.of("type", "link", "attrs", Map.of("href", "javascript:alert(1)")))))))) {
            assertThatThrownBy(() -> new NoteContent(Map.of("type", "doc", "content", List.of(node))))
                    .isInstanceOf(DomainException.class);
        }
    }

    @Test
    void shouldRejectExcessiveDepthAndNodeCount() {
        Map<String, Object> node = Map.of("type", "paragraph");
        for (int index = 0; index < 22; index++) {
            node = Map.of("type", "blockquote", "content", List.of(node));
        }
        Map<String, Object> deep = node;
        assertThatThrownBy(() -> new NoteContent(Map.of("type", "doc", "content", List.of(deep))))
                .isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> new NoteContent(Map.of("type", "doc",
                "content", java.util.Collections.nCopies(2001, Map.of("type", "paragraph")))))
                .isInstanceOf(DomainException.class);
    }
}
