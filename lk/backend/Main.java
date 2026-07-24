import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Main {

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/predict", new PredictHandler());
        server.setExecutor(null);
        server.start();
        System.out.println("Server started on http://localhost:8080");
        System.out.println("Waiting for requests from the frontend...");
    }

    static class PredictHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws java.io.IOException {

            // Handle CORS (needed since frontend is opened as a local file)
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            if (exchange.getRequestMethod().equalsIgnoreCase("OPTIONS")) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!exchange.getRequestMethod().equalsIgnoreCase("POST")) {
                String msg = "{\"error\":\"Only POST is supported\"}";
                exchange.sendResponseHeaders(405, msg.length());
                exchange.getResponseBody().write(msg.getBytes());
                exchange.getResponseBody().close();
                return;
            }

            // Read request body
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(exchange.getRequestBody()));
            StringBuilder body = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                body.append(line);
            }

            String json = body.toString();
            double budget = extractValue(json, "budget");
            double reach = extractValue(json, "reach");
            double engagement = extractValue(json, "engagement");
            double duration = extractValue(json, "duration");

            String responseJson;
            try {
                String result = runPythonModel(budget, reach, engagement, duration);

                if (result.startsWith("ERROR")) {
                    responseJson = "{\"error\":\"" + result + "\"}";
                } else {
                    // result looks like: PREDICTION:52.3|CATEGORY:Medium
                    String[] parts = result.split("\\|");
                    String prediction = parts[0].split(":")[1];
                    String category = parts[1].split(":")[1];
                    responseJson = "{\"prediction\":" + prediction + ",\"category\":\"" + category + "\"}";
                }
            } catch (Exception e) {
                responseJson = "{\"error\":\"" + e.getMessage() + "\"}";
            }

            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, responseJson.length());
            OutputStream os = exchange.getResponseBody();
            os.write(responseJson.getBytes());
            os.close();
        }

        private double extractValue(String json, String key) {
            Pattern pattern = Pattern.compile("\"" + key + "\"\\s*:\\s*([0-9.]+)");
            Matcher matcher = pattern.matcher(json);
            if (matcher.find()) {
                return Double.parseDouble(matcher.group(1));
            }
            return 0.0;
        }

        private String runPythonModel(double budget, double reach, double engagement, double duration) throws Exception {
            ProcessBuilder pb = new ProcessBuilder(
                    "python", "model.py",
                    String.valueOf(budget),
                    String.valueOf(reach),
                    String.valueOf(engagement),
                    String.valueOf(duration)
            );
            pb.directory(new java.io.File("../ml"));
            pb.redirectErrorStream(true);

            Process process = pb.start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line);
            }
            process.waitFor();
            return output.toString().trim();
        }
    }
}