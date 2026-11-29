import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dao.CurrencyDao;
import dao.ExchangeRateDao;
import entity.Currency;
import entity.ExchangeRate;
import exceptions.DaoException;
import org.example.ConnectionManager;
import org.postgresql.jdbc.PgResultSet;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class DaoRunner {

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);


        server.createContext("/currencies", exchange -> {
            String method = exchange.getRequestMethod();

            if (method.equals("GET")) {
                try {
                    var currencies = CurrencyDao.getInstance().findAll();
                    ResponseUtil.sendJson(exchange, 200, currencies);
                } catch (DaoException e) {
                    ResponseUtil.sendError(exchange, 500, "База данных недоступна");
                }
            } else if (method.equals("POST")) {

                byte[] bytes = exchange.getRequestBody().readAllBytes();
                String body = new String(bytes, StandardCharsets.UTF_8);

                Map<String, String> form = ResponseUtil.parseForm(body);

                String name = form.get("name");
                String code = form.get("code");
                String sign = form.get("sign");

                if (name == null || name.isBlank()
                        || code == null || code.isBlank()
                        || sign == null || sign.isBlank()) {
                    ResponseUtil.sendError(exchange, 400, "Отсутствует нужное поле формы");
                    return;
                }
                code = code.toUpperCase(Locale.ROOT);
                try {
                    var currency = CurrencyDao.getInstance().findByCode(code);

                    if (currency.isPresent()) {
                        ResponseUtil.sendError(exchange, 409, "Валюта с таким кодом уже существует");
                        return;
                    }
                    Currency cur = new Currency(0, code, name, sign);

                    Currency savedCurrency = CurrencyDao.getInstance().save(cur);
                    ResponseUtil.sendJson(exchange, 201, savedCurrency);

                } catch (DaoException e) {
                    ResponseUtil.sendError(exchange, 500, "База данных недоступна");
                }

            } else {
                ResponseUtil.sendError(exchange, 405, "Метод не поддерживается");
            }
        });


        server.createContext("/currency", exchange -> {
            String method = exchange.getRequestMethod();
            if (!(method.equals("GET"))) {
                ResponseUtil.sendError(exchange, 405, "Метод не поддерживается");
                return;
            }
            String path = exchange.getRequestURI().getPath();
            String[] result = path.split("/");
            if (result.length < 3) {
                ResponseUtil.sendError(exchange, 400, "Код валюты отсутствует в адресе");
                return;
            } else {
                String code = result[2];
                try {
                    var currency = CurrencyDao.getInstance().findByCode(code.toUpperCase(Locale.ROOT));
                    if (currency.isEmpty()) {
                        ResponseUtil.sendError(exchange, 404, "Валюта не найдена");
                    } else {
                        ResponseUtil.sendJson(exchange, 200, currency.get());
                    }
                } catch (DaoException e) {
                    ResponseUtil.sendError(exchange, 500, "База данных недоступна");
                }
            }
        });


        server.createContext("/exchangeRates", exchange -> {
            String method = exchange.getRequestMethod();

            if (method.equals("GET")) {
                try {
                    var rates = ExchangeRateDao.getInstance().findAll();
                    ResponseUtil.sendJson(exchange, 200, rates);
                } catch (DaoException e) {
                    ResponseUtil.sendError(exchange, 500, "База данных недоступна");
                }
            } else if (method.equals("POST")) {

                byte[] bytes = exchange.getRequestBody().readAllBytes();
                String body = new String(bytes, StandardCharsets.UTF_8);

                Map<String, String> form = ResponseUtil.parseForm(body);

                String baseCurrencyCode = form.get("baseCurrencyCode");
                String targetCurrencyCode = form.get("targetCurrencyCode");
                String rate = form.get("rate");
                if (baseCurrencyCode == null || baseCurrencyCode.isBlank()
                        || targetCurrencyCode == null || targetCurrencyCode.isBlank()
                        || rate == null || rate.isBlank()) {
                    ResponseUtil.sendError(exchange, 400, "Отсутствует нужное поле формы");
                    return;
                }
                baseCurrencyCode = baseCurrencyCode.toUpperCase(Locale.ROOT);
                targetCurrencyCode = targetCurrencyCode.toUpperCase(Locale.ROOT);

                BigDecimal rateValue;
                try {
                    rateValue = new BigDecimal(rate);
                } catch (NumberFormatException e) {
                    ResponseUtil.sendError(exchange, 400, "Тип данных не соответствует заданному");
                    return;
                }

                if (rateValue.compareTo(BigDecimal.ZERO) <= 0) {
                    ResponseUtil.sendError(exchange, 400, "Курс должен быть больше нуля");
                    return;
                }
                try {
                    var baseCurrency = CurrencyDao.getInstance().findByCode(baseCurrencyCode);
                    var baseCurrency1 = CurrencyDao.getInstance().findByCode(targetCurrencyCode);
                    if (baseCurrency.isEmpty() || baseCurrency1.isEmpty()) {
                        ResponseUtil.sendError(exchange, 404, "Значение валюты пустое");
                        return;
                    }
                    var existingRate = ExchangeRateDao.getInstance()
                            .findByPair(baseCurrencyCode, targetCurrencyCode);
                    if (existingRate.isPresent()) {
                        ResponseUtil.sendError(exchange, 409, "Валютная пара с таким кодом уже существует");
                        return;
                    }

                    ExchangeRate exchangeRate = new ExchangeRate(
                            0,
                            baseCurrency.get(),
                            baseCurrency1.get(),
                            rateValue
                    );
                    ExchangeRate savedRate = ExchangeRateDao.getInstance().save(exchangeRate);
                    ResponseUtil.sendJson(exchange, 201, savedRate);


                } catch (DaoException e) {
                    ResponseUtil.sendError(exchange, 500, "База данных недоступна");
                }

            } else {
                ResponseUtil.sendError(exchange, 405, "Метод не поддерживается");
            }
        });

        server.createContext("/exchangeRate", exchange -> {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();
            String[] result = path.split("/");

            if (result.length < 3 || result[2].isBlank()) {
                ResponseUtil.sendError(exchange, 400, "Код валютной пары отсутствует в адресе");
                return;
            }

            String pair = result[2].toUpperCase(Locale.ROOT);

            if (pair.length() != 6) {
                ResponseUtil.sendError(exchange, 400, "Некорректный код валютной пары");
                return;
            }
            String baseCurrency = pair.substring(0, 3);
            String targetCurrency = pair.substring(3, 6);
            if (method.equals("GET")) {
                try {
                    var rate = ExchangeRateDao.getInstance()
                            .findByPair(baseCurrency, targetCurrency);

                    if (rate.isEmpty()) {
                        ResponseUtil.sendError(exchange, 404, "Курс валют не найден");
                        return;
                    }
                    ResponseUtil.sendJson(exchange, 200, rate.get());

                } catch (DaoException e) {
                    ResponseUtil.sendError(exchange, 500, "База данных недоступна");
                }
            } else if (method.equals("PATCH")) {
                byte[] bytes = exchange.getRequestBody().readAllBytes();
                String body = new String(bytes, StandardCharsets.UTF_8);

                Map<String, String> form = ResponseUtil.parseForm(body);

                String rate = form.get("rate");
                if  (rate == null || rate.isBlank()) {
                    ResponseUtil.sendError(exchange, 400, "Отсутствует нужное поле формы");
                    return;
                }
                BigDecimal rateValue;
                try {
                    rateValue = new BigDecimal(rate);
                } catch (NumberFormatException e) {
                    ResponseUtil.sendError(exchange, 400, "Курс должен быть числом");
                    return;
                }
                if (rateValue.compareTo(BigDecimal.ZERO) <= 0) {
                    ResponseUtil.sendError(exchange, 400, "Курс должен быть больше нуля");
                    return;
                }

                try {
                    var maybeRate = ExchangeRateDao.getInstance().findByPair(baseCurrency, targetCurrency);
                    if (maybeRate.isEmpty()) {
                        ResponseUtil.sendError(exchange, 404, "Валютная пара отсутствует в базе данных");
                        return;
                    }
                    ExchangeRate exchangeRate = maybeRate.get();
                    exchangeRate.setRate(rateValue);
                    ExchangeRateDao.getInstance().update(exchangeRate);
                    ResponseUtil.sendJson(exchange, 200, exchangeRate);
                } catch (DaoException e) {
                    ResponseUtil.sendError(exchange, 500, "База данных недоступна");
                }

            } else {
                ResponseUtil.sendError(exchange, 405, "Метод не поддерживается ");
            }
        });

        server.createContext("/exchange", exchange1 -> {
            String method = exchange1.getRequestMethod();


            if (!method.equals("GET")) {
                ResponseUtil.sendError(exchange1, 405, "Метод не поддерживается");
                return;
            }
            String query = exchange1.getRequestURI().getQuery();

            if (query == null || query.isBlank()) {
                ResponseUtil.sendError(exchange1, 400, "Отсутствует параметры запроса");
                return;
            }
            Map<String, String> params = ResponseUtil.parseForm(query);

            String from = params.get("from");
            String to = params.get("to");
            String amount = params.get("amount");

            if (from == null || from.isBlank()
                    || to == null || to.isBlank()
                    || amount == null || amount.isBlank()) {
                ResponseUtil.sendError(exchange1, 400, "Отсутствует нужный параметр");
                return;
            }
            BigDecimal amountValue;
            try {
                amountValue = new BigDecimal(amount);
            } catch (NumberFormatException e) {
                ResponseUtil.sendError(exchange1, 400, "Сумма должна быть числом");
                return;
            }
            if (amountValue.compareTo(BigDecimal.ZERO) <= 0) {
                ResponseUtil.sendError(exchange1, 400, "Сумма должна быть больше нуля");
                return;
            }
            from = from.toUpperCase(Locale.ROOT);
            to = to.toUpperCase(Locale.ROOT);

            try {
                BigDecimal rate = null;

                var maybeRate = ExchangeRateDao.getInstance()
                        .findByPair(from, to);
                if (maybeRate.isPresent()) {
                    ExchangeRate exchangeRate = maybeRate.get();

                    rate = exchangeRate.getRate();

                }
                if (rate == null){
                    var maybeReverseRate = ExchangeRateDao.getInstance().findByPair(to, from);
                    if (maybeReverseRate.isPresent()) {
                        ExchangeRate exchangeRate = maybeReverseRate.get();
                        rate = BigDecimal.ONE.divide(
                                exchangeRate.getRate(),
                                6,
                                RoundingMode.HALF_UP
                        );
                    }
                }
                    if (rate == null) {
                        var usdToFrom = ExchangeRateDao.getInstance().findByPair("USD", from);
                        var usdToTo = ExchangeRateDao.getInstance().findByPair("USD", to);
                        if (usdToFrom.isPresent() && usdToTo.isPresent()) {
                            rate = usdToTo.get().getRate().divide(
                                    usdToFrom.get().getRate(),
                                    6,
                                    RoundingMode.HALF_UP
                            );
                        }
                    }
                    if (rate == null) {
                        ResponseUtil.sendError(exchange1, 404, "Валютная пара отсутствует в базе данных");
                        return;
                    }

                    var maybeBaseCurrency = CurrencyDao.getInstance().findByCode(from);
                    var maybeTargetCurrency = CurrencyDao.getInstance().findByCode(to);

                    if (maybeBaseCurrency.isEmpty() || maybeTargetCurrency.isEmpty()) {
                        ResponseUtil.sendError(exchange1, 404, "Валюта отсутствует в базе данных");
                        return;
                    }

                    Currency baseCurrency = maybeBaseCurrency.get();
                    Currency targetCurrency = maybeTargetCurrency.get();

                    BigDecimal convertedAmount = rate.multiply(amountValue).setScale(2, RoundingMode.HALF_UP);

                    Map<String, Object> response = new LinkedHashMap<>();
                    response.put("baseCurrency", baseCurrency);
                    response.put("targetCurrency", targetCurrency);
                    response.put("rate", rate);
                    response.put("amount", amountValue);
                    response.put("convertedAmount", convertedAmount);

                    ResponseUtil.sendJson(exchange1, 200, response);
            } catch (DaoException e) {
                ResponseUtil.sendError(exchange1, 500, "База данных недоступна");
            }



        });
        server.start();
    }
}
