package com.equipcare.common.validation;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;

import java.io.IOException;

/**
 * Phase 8: cleans a text field while the JSON body is read, BEFORE validation runs.
 *   "  9848010002 " becomes "9848010002"   (spaces removed at both ends)
 *   "   "           becomes null           (an empty optional field counts as "not filled in")
 *
 * Why null for empty text? Then one rule fits both cases:
 *   - a required field also has @NotBlank, so null is rejected;
 *   - an optional field only has @Pattern, and @Pattern accepts null, so it is checked only when filled in.
 *
 * Use it on a DTO field:  @JsonDeserialize(using = TrimToNullDeserializer.class)
 */
public class TrimToNullDeserializer extends StdDeserializer<String> {

    public TrimToNullDeserializer() {
        super(String.class);
    }

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String value = parser.getValueAsString();
        return InputNormalizer.trimToNull(value);
    }
}
