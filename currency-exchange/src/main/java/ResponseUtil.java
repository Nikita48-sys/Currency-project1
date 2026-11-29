import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import dao.CurrencyDao;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;


public class ResponseUtil {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public static void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        String result = OBJECT_MAPPER.writeValueAsString(body);
        byte[] bytes = result.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    public static void sendError(HttpExchange exchange, int status, String message) throws IOException {
        sendJson(exchange, status, Map.of("message", message));

    }

    public static Map<String, String> parseForm(String body) {
        Map<String, String> saveParse = new HashMap<>();
        String[] bodyCut = body.split("&");
        for (String part : bodyCut) {
            String[] keyValue = part.split("=", 2);
            if (keyValue.length < 2) {
                continue;
            }
            String key = URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8);
            String value = URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8);
            saveParse.put(key, value);

        }
        return saveParse;
    }
}