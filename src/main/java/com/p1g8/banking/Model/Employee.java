package com.p1g8.banking.model;

import java.time.Instant;

public class Employee {
    private final long employeeId;
    private final String firstName;
    private final String lastName;
    private final String userName;

    private final String passwordHash;

    private final Instant createdAt;

    public Employee(long employeeId, String firstName, String lastName, String userName, String passwordHash, Instant createdAt) {
        this.employeeId = employeeId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.userName = userName;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
    }

   @Override
   public String toString(){
      return "Employee[Id = " + employeeId + ", firstName = " + firstName +
            ", lastName = " + lastName + ", user = " + userName + "]";
   }

    public long getEmployeeId() {
        return employeeId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getUserName() {
        return userName;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}