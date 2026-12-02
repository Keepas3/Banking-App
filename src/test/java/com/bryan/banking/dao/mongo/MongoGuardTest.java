package com.bryan.banking.dao.mongo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.bryan.banking.exception.DataAccessException;
import com.mongodb.MongoException;

class MongoGuardTest {

    @Test
    void returnsTheResultWhenNothingFails() {
        assertEquals("ok", MongoGuard.run("Could not read.", () -> "ok"));
    }

    @Test
    void driverErrorBecomesAFriendlyMessageWithTheOriginalAsCause() {
        MongoException driverError = new MongoException("E11000 duplicate key at 10.0.0.5:27017");

        DataAccessException error = assertThrows(DataAccessException.class,
                () -> MongoGuard.run("Could not save the note.", () -> {
                    throw driverError;
                }));

        assertEquals("Could not save the note.", error.getMessage());
        assertFalse(error.getMessage().contains("E11000"));
        assertSame(driverError, error.getCause());
    }

    @Test
    void errorsThatAreNotDatabaseErrorsPassThroughUnchanged() {
        assertThrows(IllegalArgumentException.class,
                () -> MongoGuard.run("Could not read.", () -> {
                    throw new IllegalArgumentException("bad input");
                }));
    }
}
