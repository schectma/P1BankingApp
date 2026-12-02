package com.p1g8.banking.ui;

import java.io.InputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

/**
 * Reads menu choices and typed values from the console and prints messages.
 * Re-prompts on invalid input instead of throwing, so menu code never has
 * to handle a parsing error.
 */
public class ConsoleIO {
    private final Scanner scanner;
    private final PrintStream out;

    public ConsoleIO(InputStream in, PrintStream out) {
        this.scanner = new Scanner(in);
        this.out = out;
    }

    public void print(String message) {
        out.println(message);
    }

    public String readLine(String prompt) {
        out.print(prompt);
        return scanner.nextLine().trim();
    }

    public String readNonBlank(String prompt) {
        String value = readLine(prompt);
        while (value.isBlank()) {
            print("This field cannot be blank.");
            value = readLine(prompt);
        }
        return value;
    }

    public int readInt(String prompt) {
        while (true) {
            String value = readLine(prompt);
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                print("Please enter a whole number.");
            }
        }
    }

    public long readLong(String prompt) {
        while (true) {
            String value = readLine(prompt);
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException e) {
                print("Please enter a whole number.");
            }
        }
    }

    /** Reads a whole number, or returns null if the user leaves it blank. */
    public Long readOptionalLong(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value.isBlank()) {
                return null;
            }
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException e) {
                print("Please enter a whole number, or leave it blank.");
            }
        }
    }

    public BigDecimal readAmount(String prompt) {
        while (true) {
            String value = readLine(prompt);
            try {
                return new BigDecimal(value);
            } catch (NumberFormatException e) {
                print("Please enter a valid amount, e.g. 25.00");
            }
        }
    }

    /** Reads a calendar date like 2026-01-31 and returns the start of that day, UTC. */
    public Instant readDate(String prompt) {
        while (true) {
            String value = readLine(prompt + " (yyyy-MM-dd): ");
            try {
                return LocalDate.parse(value).atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
            } catch (DateTimeParseException e) {
                print("Please enter a date like 2026-01-31.");
            }
        }
    }

    public boolean readYesNo(String prompt) {
        while (true) {
            String value = readLine(prompt + " (y/n): ").toLowerCase();
            if (value.equals("y")) {
                return true;
            }
            if (value.equals("n")) {
                return false;
            }
            print("Please enter y or n.");
        }
    }
}
