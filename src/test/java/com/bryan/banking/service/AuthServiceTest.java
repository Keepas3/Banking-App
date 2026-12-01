package com.bryan.banking.service;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.bryan.banking.dao.InMemoryCustomerDAO;
import com.bryan.banking.dao.InMemoryEmployeeDAO;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.Customer;
import com.bryan.banking.model.Employee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    private InMemoryCustomerDAO customerDAO;
    private InMemoryEmployeeDAO employeeDAO;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        customerDAO = new InMemoryCustomerDAO();
        employeeDAO = new InMemoryEmployeeDAO();
        authService = new AuthService(customerDAO, employeeDAO);
    }

    @Test
    void registerCustomerHashesPasswordAndSaves() {
        Customer saved = authService.registerCustomer(
            "alice", "secret123", "Alice Smith", "alice@example.com", "555-0100");

        assertTrue(saved.getId() > 0);
        assertEquals("alice", saved.getUsername());
        assertNotEquals("secret123", saved.getPasswordHash());
        assertTrue(BCrypt.verifyer().verify("secret123".toCharArray(), saved.getPasswordHash()).verified);
    }

    @Test
    void registerRejectsInvalidInputsAndDuplicates() {
        authService.registerCustomer("alice", "secret123", "Alice Smith", "alice@example.com", null);

        assertThrows(BankingException.class, () ->
            authService.registerCustomer(" ", "secret123", "Bob", "bob@example.com", null));
        assertThrows(BankingException.class, () ->
            authService.registerCustomer("bob", "123", "Bob", "bob@example.com", null));
        assertThrows(BankingException.class, () ->
            authService.registerCustomer("bob", "secret123", "Bob", "invalid-email", null));
        assertThrows(BankingException.class, () ->
            authService.registerCustomer("alice", "secret123", "Alice 2", "alice2@example.com", null));
        assertThrows(BankingException.class, () ->
            authService.registerCustomer("alice2", "secret123", "Alice 2", "ALICE@example.com", null));
    }

    @Test
    void loginCustomerVerifiesCredentials() {
        authService.registerCustomer("alice", "secret123", "Alice Smith", "alice@example.com", null);

        Customer loggedIn = authService.loginCustomer("alice", "secret123");
        assertEquals("Alice Smith", loggedIn.getFullName());

        assertThrows(BankingException.class, () -> authService.loginCustomer("alice", "wrongpass"));
        assertThrows(BankingException.class, () -> authService.loginCustomer("unknown", "secret123"));
    }

    @Test
    void loginEmployeeVerifiesCredentials() {
        authService.ensureDefaultEmployee("admin", "admin123", "Bank Admin", "admin@bankapp.local");

        Employee emp = authService.loginEmployee("admin", "admin123");
        assertEquals("Bank Admin", emp.getFullName());

        assertThrows(BankingException.class, () -> authService.loginEmployee("admin", "wrong"));
        assertThrows(BankingException.class, () -> authService.loginEmployee("noone", "admin123"));
    }

    @Test
    void updateProfileRejectsDuplicateEmailAndInvalidFields() {
        Customer alice = authService.registerCustomer("alice", "secret123", "Alice", "alice@example.com", null);
        authService.registerCustomer("bob", "secret123", "Bob", "bob@example.com", null);

        assertThrows(BankingException.class, () ->
            authService.updateProfile(alice, "Alice", "bob@example.com", "555-1111"));
        assertThrows(BankingException.class, () ->
            authService.updateProfile(alice, "", "alice@example.com", null));

        authService.updateProfile(alice, "Alice Updated", "alice.new@example.com", "555-2222");
        Customer reloaded = customerDAO.findById(alice.getId()).orElseThrow();
        assertEquals("Alice Updated", reloaded.getFullName());
        assertEquals("alice.new@example.com", reloaded.getEmail());
    }

    @Test
    void updatePasswordRequiresValidCurrentPassword() {
        Customer alice = authService.registerCustomer("alice", "secret123", "Alice", "alice@example.com", null);

        assertThrows(BankingException.class, () ->
            authService.updatePassword(alice, "wrongold", "newpass123"));
        assertThrows(BankingException.class, () ->
            authService.updatePassword(alice, "secret123", "123"));

        authService.updatePassword(alice, "secret123", "newpass123");
        assertNotNull(authService.loginCustomer("alice", "newpass123"));
    }

    @Test
    void employeeCustomerLookupEnforcesEmployeeRole() {
        Customer alice = authService.registerCustomer("alice", "secret123", "Alice Smith", "alice@example.com", null);
        authService.ensureDefaultEmployee("admin", "admin123", "Bank Admin", "admin@bankapp.local");
        Employee emp = authService.loginEmployee("admin", "admin123");

        assertThrows(BankingException.class, () -> authService.getCustomerById(null, alice.getId()));
        assertThrows(BankingException.class, () -> authService.searchCustomers(null, "alice"));

        assertEquals("alice", authService.getCustomerById(emp, alice.getId()).getUsername());
        List<Customer> found = authService.searchCustomers(emp, "smith");
        assertEquals(1, found.size());
    }
}
