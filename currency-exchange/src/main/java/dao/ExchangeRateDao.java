package dao;

import entity.Currency;
import entity.ExchangeRate;
import exceptions.DaoException;
import org.example.ConnectionManager;

import java.sql.ConnectionBuilder;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ExchangeRateDao {

    private static final ExchangeRateDao INSTANCE = new ExchangeRateDao();

    private static final String FIND_ALL_SQL = """
            SELECT base.id AS base_id,
                   exchangerates.id AS rate_id,
                   target.id AS target_id,
                   exchangerates.rate AS rate,
                   base.code AS base_code,
                   target.code AS target_code,
                   base.fullname AS base_fullname,
                   target.fullName AS target_fullname,
                   base.sign AS base_sign,
                   target.sign AS target_sign
         
            FROM exchangerates
            JOIN currencies base
                ON exchangerates.baseCurrencyid = base.id
            JOIN currencies target
            ON exchangerates.targetCurrencyid = target.id;
            
            """;

    private static final String UPDATE_SQL = """
            UPDATE exchangerates
            SET rate = ?
            WHERE id = ?
            """;


    private static final String SAVE_SQL = """
            INSERT INTO exchangerates(basecurrencyid, targetcurrencyid, rate)
            VALUES (?,?,?)
            """;


    private static final String RATE_SEARCH = """
             SELECT base.id AS base_id,
                   exchangerates.id AS rate_id,
                   target.id AS target_id,
                   exchangerates.rate AS rate,
                   base.code AS base_code,
                   target.code AS target_code,
                   base.fullname AS base_fullname,
                   target.fullName AS target_fullname,
                   base.sign AS base_sign,
                   target.sign AS target_sign
            FROM exchangerates
            JOIN currencies base
                ON exchangerates.baseCurrencyid = base.id
            JOIN currencies target
            ON exchangerates.targetCurrencyid = target.id
            WHERE base.code = ? AND target.code = ?
            """;

    public Optional<ExchangeRate> findByPair(String baseCurrency, String targretCurrency) {
        try (var connection = ConnectionManager.open();
        var preparedStatement = connection.prepareStatement(RATE_SEARCH)) {
            preparedStatement.setString(1, baseCurrency);
            preparedStatement.setString(2, targretCurrency);

            var resultSet = preparedStatement.executeQuery();
            ExchangeRate exchangeRate = null;
            if (resultSet.next()) {
                exchangeRate = buildCurrencies(
                        resultSet
                );
            }
            return Optional.ofNullable(exchangeRate);
        } catch (SQLException throwables) {
            throw new DaoException(throwables);
        }
    }




    private ExchangeRateDao() {

    }

    public ExchangeRate save(ExchangeRate exchangeRate) {
        try (var connection = ConnectionManager.open();
        var preparedStatement = connection.prepareStatement(SAVE_SQL, Statement.RETURN_GENERATED_KEYS)) {
            preparedStatement.setInt(1, exchangeRate.getBasecurrencyid().getId());
            preparedStatement.setInt(2, exchangeRate.getTargetcurrencyid().getId());
            preparedStatement.setBigDecimal(3, exchangeRate.getRate());

            preparedStatement.executeUpdate();

            var generatedKeys = preparedStatement.getGeneratedKeys();
            if (generatedKeys.next()) {
                exchangeRate.setId(generatedKeys.getInt("id"));
            }
            return exchangeRate;
        } catch (SQLException throwables) {
            throw new DaoException(throwables);
        }
    }

    public List<ExchangeRate> findAll() {
        try (var connection = ConnectionManager.open();
        var preparedStatement = connection.prepareStatement(FIND_ALL_SQL)) {
        var resultSet = preparedStatement.executeQuery();
        List<ExchangeRate> exchangerates = new ArrayList<>();
        while(resultSet.next()) {
            exchangerates.add(buildCurrencies(resultSet));
        }
        return exchangerates;
        } catch (SQLException throwables) {
            throw new DaoException(throwables);
        }
    }

    private ExchangeRate buildCurrencies(ResultSet resultSet) throws SQLException {
        return new ExchangeRate(
                resultSet.getInt("rate_id"),
                buildCurrency("base", resultSet),
                buildCurrency("target", resultSet),
                resultSet.getBigDecimal("rate")
        );
    }

    private Currency buildCurrency( String prefix, ResultSet resultSet) throws SQLException {
        return new Currency(
                resultSet.getInt(prefix + "_id"),
                resultSet.getString(prefix + "_code"),
                resultSet.getString(prefix + "_fullName"),
                resultSet.getString(prefix + "_sign")
        );
    }

    public void update(ExchangeRate exchangeRate) {
        try (var connection = ConnectionManager.open();
        var preparedStatement = connection.prepareStatement(UPDATE_SQL)) {
            preparedStatement.setBigDecimal(1, exchangeRate.getRate());
            preparedStatement.setInt(2, exchangeRate.getId());
        preparedStatement.executeUpdate();
        } catch (SQLException throwables) {
            throw new DaoException(throwables);
        }

    }

    


    public static ExchangeRateDao getInstance(){
        return INSTANCE;
    }

}
