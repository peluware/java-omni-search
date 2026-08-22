package com.peluware.omnisearch.rsql;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DefaultRsqlArgumentParserTest {

    private final DefaultRsqlArgumentParser parser = new DefaultRsqlArgumentParser();

    @Test
    void nullTextIsLiteralForStringType() {
        assertEquals("null", parser.parse("null", String.class));
    }

    @Test
    void nullTextIsNotParseableForNonStringType() {
        assertThrows(RsqlArgumentFormatException.class, () -> parser.parse("null", Long.class));
    }

    @Test
    void emptyStringIsPreservedForStringType() {
        assertEquals("", parser.parse("", String.class));
    }

    @Test
    void blankStringIsPreservedAsEmptyForStringType() {
        assertEquals("", parser.parse("   ", String.class));
    }

    @Test
    void emptyStringResolvesToNullForNonStringType() {
        assertNull(parser.parse("", Long.class));
    }

    @Test
    void ordinaryValuesStillParse() {
        assertEquals("john", parser.parse("john", String.class));
        assertEquals(42L, parser.parse("42", Long.class));
    }
}
