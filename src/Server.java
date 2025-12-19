import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class Server{
    private static final HashSet<String> logins = new HashSet<>();
    private static final Map<String, Integer> CHOICES = Map.of(
            "rock", 0, "0", 0,
            "paper", 1, "1", 1,
            "scissors", 2, "2", 2
    );
    private static final List<List<Integer>> RESULTS = List.of(
            List.of(0, -1, 1),
            List.of(1, 0, -1),
            List.of(-1, 1, 0)
    );


    public static void main(String[] args) throws IOException{
        HttpServer server = HttpServer.create(new InetSocketAddress(8000), 0);
        server.createContext("/login", new LoginHandler());
        server.createContext("/image", new ImageHandler());
        server.createContext("/game", new GameHandler());
        server.createContext("/delete", new DeleteHandler());

        server.start();
        System.out.println("Server started at http://localhost:8000/");
    }

    static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            if (!ex.getRequestMethod().equals("GET")){
                sendAccessDenied(ex);
                return;
            }
            String resp = "login: " + createLogin();
            sendResponse(ex, resp);
        }

    }
    static class ImageHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            if(!ex.getRequestMethod().equals("GET") || !validLogin(ex)){
                sendAccessDenied(ex);
                return;
            }
            File file = new File("C:/Users/Elmir/IdeaProjects/Java_learning/src/test.jpg");
            if (!file.exists()){
                System.out.println("File not exists");
                return;
            }
            byte[] bytes = Files.readAllBytes(file.toPath());
            ex.getResponseHeaders().set("Content-Type", "image/jpg");
            ex.sendResponseHeaders(200, bytes.length);
            OutputStream os = ex.getResponseBody();
            os.write(bytes);
            os.close();
        }
    }

    static class GameHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            if (!ex.getRequestMethod().equals("POST") || !validLogin(ex)) {
                sendAccessDenied(ex);
                return;
            }

            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

            Integer player_choice = CHOICES.get(body);

            if (player_choice == null){
                sendResponse(ex, "invalid choice");
            }

            int server_choice = new Random().nextInt(3);

            int result = RESULTS.get(player_choice).get(server_choice);
            if (result == 1){
                sendResponse(ex, "Player win");
            }
            else if (result == 0){
                sendResponse(ex, "Draw");
            }
            else if(result == -1){
                sendResponse(ex, "Server win");
            }
        }
    }

    static class DeleteHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange ex) throws IOException {
            if (!ex.getRequestMethod().equals("DELETE") || !validLogin(ex)) {
                sendAccessDenied(ex);
                return;
            }

            String query = ex.getRequestURI().getQuery();

            String path = ParseQueryParam(query, "path");

            if (path == null) {
                sendResponse(ex, "Missing or empty 'path' parameter");
                return;
            }

            try{
                Path target = Paths.get("").toAbsolutePath().resolve(path);
                if (Files.deleteIfExists(target)) {
                    sendResponse(ex, "File deleted successfully: " + path);
                }
                else {
                    sendResponse(ex, "File not found or already deleted: " + path);
                }
            }
            catch (Exception e) {
                sendResponse(ex, "Error deleting file: " + e.getMessage());
            }
        }
    }

    private static String ParseQueryParam(String query, String key){
        if (query == null) return null;
        for (String pair: query.split("&")){
            String[] kv = pair.split("=", 2);
            if (kv.length == 2 && key.equals(kv[0])){
                return kv[1];
            }
        }
        return null;
    }

    private static void sendResponse(HttpExchange ex, String resp) throws IOException {
        ex.sendResponseHeaders(200, resp.length());
        OutputStream os = ex.getResponseBody();
        os.write(resp.getBytes());
        os.close();
    }

    private static boolean validLogin(HttpExchange ex){
        String header = ex.getRequestHeaders().getFirst("login");
        return header != null && logins.contains(header);
    }

    private static void sendAccessDenied(HttpExchange exchange) throws IOException {
        String resp = "Access denied";
        exchange.sendResponseHeaders(403, resp.length());
        OutputStream os = exchange.getResponseBody();
        os.write(resp.getBytes());
        os.close();


    }
    private static String createLogin(){
        String login;
        do{
            login = UUID.randomUUID().toString();
        }
        while(!logins.add(login));
        return login;
    }
}
