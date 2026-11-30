package com.learning.job_processing_platform;

import java.sql.Connection;
import java.sql.DriverManager;

public class JdbcScopeTest {
    public static void main(String[] args) throws Exception {
        Connection connection = DriverManager.getConnection(
                "jdbc:postgresql://localhost:5432/testdb",
                "postgres",
                "password");

        System.out.println("Connected: " + connection.isValid(2));

        connection.close();
    }
}
