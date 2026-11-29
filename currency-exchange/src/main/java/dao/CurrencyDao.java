package dao;

import entity.Currency;
import exceptions.DaoException;
import org.example.ConnectionManager;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CurrencyDao {

    private static final CurrencyDao INSTANCE = new CurrencyDao();

    private static final String DELETE_SQL = """
            DELETE FROM currencies
            WHERE id = ?
            """;
    private static final String SAVE_SQL = """
            INSERT INTO currencies(code, fullname, sign)
            VALUES (?, ?, ?)
            """;
    private static final String UPDATE_SQL = """
            UPDATE currencies
            SET code = ?,
                fullname = ?,
                sign = ?
            WHERE id = ?
            """;

    private static final String FIND_ALL_SQL = """
            SELECT
                id,
                code, 
                fullname,
                sign
            FROM currencies
            """;

    private static final String FIND_BY_CODE = FIND_ALL_SQL + """
            WHERE code = ?
            """;

    private CurrencyDao() {
    }

    public List<Currency> findAll() {
        try(var connection = ConnectionManager.open();
        var preparedStatement = connection.prepareStatement(FIND_ALL_SQL)) {
        var resultSet = preparedStatement.executeQuery();
        List<Currency> currencies = new ArrayList<>();
        while(resultSet.next()) {
            currencies.add(buildCurrency(resultSet));
        }
        return currencies;
        } catch (SQLException throwables) {
            throw new DaoException(throwables);
        }
    }



    public Optional<Currency> findByCode(String code) {
        try ( var connection = ConnectionManager.open();
        var preparedStatement = connection.prepareStatement(FIND_BY_CODE)) {
        preparedStatement.setString(1, code);

        var resultSet = preparedStatement.executeQuery();
        Currency currency = null;
        if (resultSet.next()) {
            currency = new Currency(
              resultSet.getInt("id"),
                    resultSet.getString("code"),
                    resultSet.getString("fullname"),
                    resultSet.getString("sign")
            );
        }
        return Optional.ofNullable(currency);
        } catch(SQLException throwables) {
            throw new DaoException(throwables);
        }
    }

    private Currency buildCurrency(ResultSet resultSet) throws SQLException {
        return new Currency(
                resultSet.getInt("id"),
                resultSet.getString("code"),
                resultSet.getString("fullname"),
                resultSet.getString("sign")
        );
    }

    public void update(Currency currency) {
        try (var connection = ConnectionManager.open();
            var preparedStatement = connection.prepareStatement(UPDATE_SQL)) {
            preparedStatement.setString(1, currency.getCode());
            preparedStatement.setString(2, currency.getFullname());
            preparedStatement.setString(3, currency.getSign());
            preparedStatement.setInt(4, currency.getId());

            preparedStatement.executeUpdate();
        } catch (SQLException throwables) {
            throw new DaoException(throwables);
        }
    }

    public Currency save(Currency currency) {
     try(var connection =  ConnectionManager.open();
         var preparedStatement = connection.prepareStatement(SAVE_SQL, Statement.RETURN_GENERATED_KEYS)) {
         preparedStatement.setString(1, currency.getCode());
         preparedStatement.setString(2, currency.getFullname());
         preparedStatement.setString(3, currency.getSign());

         preparedStatement.executeUpdate();

         var generatedKeys = preparedStatement.getGeneratedKeys();
         if (generatedKeys.next()) {
             currency.setId(generatedKeys.getInt("id"));
         }
         return currency;
     } catch (SQLException throwables) {
         throw new DaoException(throwables);
     }
    }


    public boolean delete(int id) {
     try(var connection = ConnectionManager.open();
        var preparedStatement = connection.prepareStatement(DELETE_SQL)) {
        preparedStatement.setInt(1, id);

        return preparedStatement.executeUpdate() > 0;
     } catch (SQLException throwables) {
         throw new DaoException(throwables);
     }
    }

    public static CurrencyDao getInstance() {
        return INSTANCE;
    }
}