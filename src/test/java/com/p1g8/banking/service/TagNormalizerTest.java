package com.p1g8.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class TagNormalizerTest {

    @Test
    void lowercasesAndHyphenatesWords() {
        assertEquals("wire-transfer", TagNormalizer.normalize("  Wire Transfer "));
        assertEquals("fraud-review", TagNormalizer.normalize("fraud_review"));
        assertEquals("a-b", TagNormalizer.normalize("--A -- B--"));
    }

    @Test
    void trimsLowercasesAndHyphenatesCustomerRequest() {
        assertEquals("customer-request", TagNormalizer.normalize(" Customer Request "));
    }

    @Test
    void normalizeAllCollapsesDifferentSpellingsOfTheSameTag() {
        assertEquals(List.of("customer-request"),
                TagNormalizer.normalizeAll(Arrays.asList(" Customer Request ", "customer_request", "CUSTOMER-REQUEST")));
    }

    @Test
    void blankBecomesNull() {
        assertNull(TagNormalizer.normalize(null));
        assertNull(TagNormalizer.normalize("   "));
        assertNull(TagNormalizer.normalize("--"));
    }

    @Test
    void normalizeAllDropsBlanksAndDuplicates() {
        assertEquals(List.of("general", "wire-transfer"),
                TagNormalizer.normalizeAll(Arrays.asList("General", " ", "Wire Transfer", "wire-transfer", null)));
    }
}
