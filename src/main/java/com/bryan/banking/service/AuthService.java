package com.bryan.banking.service;

import at.favre.lib.crypto.bcrypt.BCrypt;
import com.bryan.banking.dao.interfaces.CustomerDAO;
import com.bryan.banking.dao.interfaces.EmployeeDAO;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.Customer;
import com.bryan.banking.model.Employee;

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
        if (email == null || !email.contains("@")) throw new BankingException("Invalid email address.");

        if (customerDAO.findByUsername(username).isPresent()) {
            throw new BankingException("Username '" + username + "' is already taken.");
        }

        String hash = BCrypt.withDefaults().hashToString(12, password.toCharArray());
        Customer customer = new Customer();
        customer.setUsername(username);
        customer.setPasswordHash(hash);
        customer.setFullName(fullName);
        customer.setEmail(email);
        customer.setPhone(phone);
        return customerDAO.create(customer);
    }

    public Customer loginCustomer(String username, String password) {
        Customer customer = customerDAO.findByUsername(username)
            .orElseThrow(() -> new BankingException("Invalid username or password."));

        boolean match = BCrypt.verifyer()
            .verify(password.toCharArray(), customer.getPasswordHash()).verified;

        if (!match) throw new BankingException("Invalid username or password.");
        return customer;
    }

    public Employee loginEmployee(String username, String password) {
        Employee employee = employeeDAO.findByUsername(username)
            .orElseThrow(() -> new BankingException("Invalid username or password."));

        boolean match = BCrypt.verifyer()
            .verify(password.toCharArray(), employee.getPasswordHash()).verified;

        if (!match) throw new BankingException("Invalid username or password.");
        return employee;
    }

    public void updateProfile(Customer customer) {
        customerDAO.updateProfile(customer);
    }

    public void updatePassword(Customer customer, String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BankingException("New password must be at least 6 characters.");
        }
        boolean match = BCrypt.verifyer()
            .verify(oldPassword.toCharArray(), customer.getPasswordHash()).verified;
        if (!match) throw new BankingException("Current password is incorrect.");
        String newHash = BCrypt.withDefaults().hashToString(12, newPassword.toCharArray());
        customerDAO.updatePassword(customer.getId(), newHash);
        customer.setPasswordHash(newHash);
    }
}
