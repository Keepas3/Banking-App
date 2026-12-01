package com.bryan.banking.dao.interfaces;

import java.util.function.Supplier;

public interface TransactionManager {

    <T> T runInTransaction(Supplier<T> work);
}
