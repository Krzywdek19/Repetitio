package pl.exceptionhandled.repetitio.note.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import pl.exceptionhandled.repetitio.shared.domain.DomainException;

public final class NoteContent {
    private static final Set<String> BLOCKS = Set.of("paragraph", "heading", "bulletList", "orderedList",
            "blockquote", "codeBlock", "horizontalRule");
    private static final Set<String> MARKS = Set.of("bold", "italic", "strike", "underline", "code");
    private final Map<String, Object> document;
    private final String searchText;

    public NoteContent(Map<String, Object> document) {
        var budget = new Budget();
        this.document = validateNode(document, null, 0, budget);
        this.searchText = budget.text.toString();
    }

    public Map<String, Object> document() { return document; }
    public String searchText() { return searchText; }

    private static Map<String, Object> validateNode(Map<?, ?> node, String parent, int depth, Budget budget) {
        if (node == null || depth > 20 || ++budget.nodes > 2000 || !(node.get("type") instanceof String type)
                || !isAllowedChild(parent, type)) {
            throw invalid();
        }
        var result = new LinkedHashMap<String, Object>();
        result.put("type", type);
        if ("text".equals(type)) {
            validateText(node, result, budget);
        } else {
            validateContainer(node, result, type, depth, budget);
        }
        return Map.copyOf(result);
    }

    private static void validateText(Map<?, ?> node, Map<String, Object> result, Budget budget) {
        if (!Set.of("type", "text", "marks").containsAll(node.keySet())
                || !(node.get("text") instanceof String text) || text.isEmpty()) {
            throw invalid();
        }
        budget.characters += text.length();
        if (budget.characters > 100000) { throw invalid(); }
        budget.text.append(text).append(' ');
        result.put("text", text);
        if (node.containsKey("marks")) {
            if (!(node.get("marks") instanceof List<?> marks) || marks.size() > MARKS.size()) { throw invalid(); }
            var safeMarks = new ArrayList<Map<String, Object>>();
            for (Object value : marks) {
                if (!(value instanceof Map<?, ?> mark) || mark.size() != 1
                        || !(mark.get("type") instanceof String type) || !MARKS.contains(type)) {
                    throw invalid();
                }
                safeMarks.add(Map.of("type", type));
            }
            result.put("marks", List.copyOf(safeMarks));
        }
    }

    private static void validateContainer(Map<?, ?> node, Map<String, Object> result,
            String type, int depth, Budget budget) {
        if (!Set.of("type", "content", "attrs").containsAll(node.keySet())) { throw invalid(); }
        if ("heading".equals(type)) {
            if (!(node.get("attrs") instanceof Map<?, ?> attributes) || attributes.size() != 1
                    || !(attributes.get("level") instanceof Number level)
                    || level.doubleValue() != level.intValue() || level.intValue() < 1 || level.intValue() > 6) {
                throw invalid();
            }
            result.put("attrs", Map.of("level", level.intValue()));
        } else if (node.containsKey("attrs")) {
            throw invalid();
        }
        if (!node.containsKey("content")) { return; }
        if (!(node.get("content") instanceof List<?> children) || children.size() > 2000) { throw invalid(); }
        var safeChildren = new ArrayList<Map<String, Object>>();
        for (Object child : children) {
            if (!(child instanceof Map<?, ?> map)) { throw invalid(); }
            safeChildren.add(validateNode(map, type, depth + 1, budget));
        }
        result.put("content", List.copyOf(safeChildren));
    }

    private static boolean isAllowedChild(String parent, String type) {
        if (parent == null) { return "doc".equals(type); }
        return switch (parent) {
            case "doc", "blockquote", "listItem" -> BLOCKS.contains(type);
            case "bulletList", "orderedList" -> "listItem".equals(type);
            case "paragraph", "heading" -> "text".equals(type) || "hardBreak".equals(type);
            case "codeBlock" -> "text".equals(type);
            default -> false;
        };
    }

    private static DomainException invalid() {
        return new DomainException(DomainException.Kind.INVALID, "Unsupported or oversized note document.");
    }

    private static final class Budget {
        private int nodes;
        private int characters;
        private final StringBuilder text = new StringBuilder();
    }
}
