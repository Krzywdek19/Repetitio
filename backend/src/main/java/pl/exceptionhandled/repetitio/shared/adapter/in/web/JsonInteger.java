package pl.exceptionhandled.repetitio.shared.adapter.in.web;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/** Prevent numeric coercion from silently changing optimistic versions or request bounds. */
public final class JsonInteger extends ValueDeserializer<Long> {
    @Override public Long deserialize(JsonParser parser, DeserializationContext context) {
        if (!parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
            return context.reportInputMismatch(Long.class, "Expected a JSON integer");
        }
        return parser.getLongValue();
    }
}
