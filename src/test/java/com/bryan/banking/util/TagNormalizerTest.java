package com.bryan.banking.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

class TagNormalizerTest {

    @Test
    void trimsLowercasesAndHyphenates() {
        assertEquals(List.of("customer-request"),
                TagNormalizer.normalize(List.of(" Customer Request ")));
    }

    @Test
    void removesDuplicates() {
        assertEquals(List.of("complaint"),
                TagNormalizer.normalize(List.of("Complaint", "complaint ")));
    }

    @Test
    void rejectsBlankTags() {
        assertThrows(IllegalArgumentException.class,
                () -> TagNormalizer.normalize(List.of("   ")));
    }
}