package org.example;

import java.sql.SQLException;

public class Main {


    public static void main(String[] args) throws SQLException {
        String sql = """
                SELECT  id,
                        code,
                        fullname,
                        sign
                FROM currencies
                """;
        try (var connection = ConnectionManager.open()) {
            var statement = connection.createStatement();
            System.out.println("Подключились");
            var executeResult = statement.executeQuery(sql);


            while (executeResult.next()) {
                System.out.println(executeResult.getLong(1));
                System.out.println(executeResult.getString("code"));
                System.out.println(executeResult.getString("fullname"));
                System.out.println(executeResult.getString("sign"));
                System.out.println("-------------------");
            }
        }
    }
}