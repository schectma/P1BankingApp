package com.p1g8.banking.ui;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleIOTest {

    private ConsoleIO io(String input, ByteArrayOutputStream out) {
        return new ConsoleIO(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out));
    }

    @Test
    void readLineReturnsTrimmedInput() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = io("  hello  \n", out);

        assertEquals("hello", io.readLine("Name: "));
    }

    @Test
    void readNonBlankRepromptsOnBlankInput() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = io("\n   \nAlex\n", out);

        assertEquals("Alex", io.readNonBlank("Name: "));
        assertTrue(out.toString().contains("cannot be blank"));
    }

    @Test
    void readIntRepromptsOnNonNumericInput() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = io("abc\n5\n", out);

        assertEquals(5, io.readInt("Pick: "));
        assertTrue(out.toString().contains("whole number"));
    }

    @Test
    void readLongRepromptsOnNonNumericInput() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = io("x\n42\n", out);

        assertEquals(42L, io.readLong("ID: "));
    }

    @Test
    void readOptionalLongReturnsNullForBlank() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = io("\n", out);

        assertNull(io.readOptionalLong("ID: "));
    }

    @Test
    void readOptionalLongRepromptsOnNonNumericInput() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = io("abc\n7\n", out);

        assertEquals(7L, io.readOptionalLong("ID: "));
    }

    @Test
    void readDateReturnsStartOfDayUtc() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = io("bad\n2026-01-31\n", out);

        assertEquals(java.time.Instant.parse("2026-01-31T00:00:00Z"), io.readDate("Date"));
        assertTrue(out.toString().contains("Please enter a date"));
    }

    @Test
    void readAmountRepromptsOnInvalidAmount() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = io("free\n25.50\n", out);

        assertEquals(new BigDecimal("25.50"), io.readAmount("Amount: "));
    }

    @Test
    void readYesNoAcceptsYAndRepromptsOnOtherInput() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = io("maybe\ny\n", out);

        assertTrue(io.readYesNo("Confirm?"));
    }

    @Test
    void readYesNoAcceptsN() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleIO io = io("n\n", out);

        assertFalse(io.readYesNo("Confirm?"));
    }
}
