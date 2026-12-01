package com.bryan.banking.service;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.bryan.banking.dao.interfaces.CustomerDAO;
import com.bryan.banking.dao.interfaces.EmployeeDAO;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.Customer;
import com.bryan.banking.model.Employee;

import java.util.List;
import java.util.Optional;

public class AuthService {

    private final CustomerDAO customerDAO;
    private final EmployeeDAO employeeDAO;

    public AuthService(CustomerDAO customerDAO, EmployeeDAO employeeDAO) {
        this.customerDAO = customerDAO;
        this.employeeDAO = employeeDAO;
    }

    public Customer registerCustomer(String username, String password,
                                     String fullName, String email, String phone) {
        if (username == null || username.isBlank()) throw new BankingException("Username cannot be empty.");
        if (password == null || password.length() < 6) throw new BankingException("Password must be at least 6 characters.");
        if (fullName == null || fullName.isBlank()) throw new BankingException("Full name cannot be empty.");
        if (email == null || !email.contains("@") || email.isBlank()) throw new BankingException("Invalid email address.");

        String cleanUsername = username.trim();
        String cleanEmail = email.trim();
        String cleanName = fullName.trim();
        String cleanPhone = (phone == null || phone.isBlank()) ? null : phone.trim();

        if (customerDAO.findByUsername(cleanUsername).isPresent()) {
            throw new BankingException("Username '" + cleanUsername + "' is already taken.");
        }
        if (customerDAO.findByEmail(cleanEmail).isPresent()) {
            throw new BankingException("Email '" + cleanEmail + "' is already registered.");
        }

        String hash = BCrypt.withDefaults().hashToString(12, password.toCharArray());
        Customer customer = new Customer();
        customer.setUsername(cleanUsername);
        customer.setPasswordHash(hash);
        customer.setFullName(cleanName);
        customer.setEmail(cleanEmail);
        customer.setPhone(cleanPhone);
        return customerDAO.create(customer);
    }

    public Customer loginCustomer(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new BankingException("Invalid username or password.");
        }
        Customer customer = customerDAO.findByUsername(username.trim())
            .orElseThrow(() -> new BankingException("Invalid username or password."));

        boolean match = BCrypt.verifyer()
            .verify(password.toCharArray(), customer.getPasswordHash()).verified;

        if (!match) throw new BankingException("Invalid username or password.");
        return customer;
    }

    public Employee loginEmployee(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new BankingException("Invalid username or password.");
        }
        Employee employee = employeeDAO.findByUsername(username.trim())
            .orElseThrow(() -> new BankingException("Invalid username or password."));

        boolean match = BCrypt.verifyer()
            .verify(password.toCharArray(), employee.getPasswordHash()).verified;

        if (!match) throw new BankingException("Invalid username or password.");
        return employee;
    }

    public void updateProfile(Customer customer, String fullName, String email, String phone) {
        if (customer == null) throw new BankingException("Customer authentication required.");
        if (fullName == null || fullName.isBlank()) throw new BankingException("Full name cannot be empty.");
        if (email == null || !email.contains("@") || email.isBlank()) throw new BankingException("Invalid email address.");

        String cleanEmail = email.trim();
        Optional<Customer> existingEmail = customerDAO.findByEmail(cleanEmail);
        if (existingEmail.isPresent() && existingEmail.get().getId() != customer.getId()) {
            throw new BankingException("Email '" + cleanEmail + "' is already registered.");
        }

        customer.setFullName(fullName.trim());
        customer.setEmail(cleanEmail);
        customer.setPhone((phone == null || phone.isBlank()) ? null : phone.trim());
        customerDAO.updateProfile(customer);
    }

    public void updatePassword(Customer customer, String oldPassword, String newPassword) {
        if (customer == null) throw new BankingException("Customer authentication required.");
        if (newPassword == null || newPassword.length() < 6) {
            throw new BankingException("New password must be at least 6 characters.");
        }
        if (oldPassword == null) throw new BankingException("Current password is incorrect.");
        boolean match = BCrypt.verifyer()
            .verify(oldPassword.toCharArray(), customer.getPasswordHash()).verified;
        if (!match) throw new BankingException("Current password is incorrect.");
        String newHash = BCrypt.withDefaults().hashToString(12, newPassword.toCharArray());
        customerDAO.updatePassword(customer.getId(), newHash);
        customer.setPasswordHash(newHash);
    }

    public Customer getCustomerById(Employee employee, int customerId) {
        if (employee == null) throw new BankingException("Employee authorization required.");
        return customerDAO.findById(customerId)
            .orElseThrow(() -> new BankingException("Customer not found: " + customerId));
    }

    public List<Customer> searchCustomers(Employee employee, String query) {
        if (employee == null) throw new BankingException("Employee authorization required.");
        if (query == null || query.isBlank()) throw new BankingException("Search query cannot be empty.");
        return customerDAO.search(query.trim());
    }

    public void ensureDefaultEmployee(String username, String password, String fullName, String email) {
        if (employeeDAO.findByUsername(username).isEmpty()) {
            Employee emp = new Employee();
            emp.setUsername(username);
            emp.setPasswordHash(BCrypt.withDefaults().hashToString(12, password.toCharArray()));
            emp.setFullName(fullName);
            emp.setEmail(email);
            employeeDAO.create(emp);
        }
    }
}
