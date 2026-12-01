package com.bryan;

import com.bryan.banking.config.AppContext;
import com.bryan.banking.ui.ConsoleUI;

public class App {
    public static void main(String[] args) {
        try {
            AppContext ctx = new AppContext();
            Runtime.getRuntime().addShutdownHook(new Thread(ctx::close));
            new ConsoleUI(ctx).start();
        } catch (Exception e) {
            System.err.println("Failed to start application: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
