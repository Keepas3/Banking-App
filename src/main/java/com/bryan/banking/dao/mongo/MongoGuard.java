package com.bryan.banking.dao.mongo;

import java.util.function.Supplier;

import com.bryan.banking.exception.DataAccessException;
import com.mongodb.MongoException;

final class MongoGuard {

    private MongoGuard() {
    }

    static <T> T run(String message, Supplier<T> work) {
        try {
            return work.get();
        } catch (MongoException e) {
            throw new DataAccessException(message, e);
        }
    }
}
