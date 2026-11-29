package android.api;

import static org.assertj.core.api.Assertions.assertThat;

import android.api.persistence.UserRepository;
import android.api.model.Lista;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class IntegrationTest {
    private static final MongoServer MONGO = new MongoServer(new MemoryBackend());
    private static final String URI_VALUE = MONGO.bindAndGetConnectionString() + "/testdb";
    private final HttpClient client = HttpClient.newHttpClient();
    @Autowired MongoTemplate mongo;
    @Autowired UserRepository users;
    @LocalServerPort int port;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("MONGODB_URI", () -> URI_VALUE);
    }

    @AfterAll
    static void shutdown() {
        MONGO.shutdownNow();
    }

    private HttpResponse<String> request(String method, String path, String login, String password, String json) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .header("Content-Type", "application/json");
        if (login != null) {
            String credentials = Base64.getEncoder().encodeToString((login + ":" + password).getBytes(StandardCharsets.UTF_8));
            request.header("Authorization", "Basic " + credentials);
        }
        request.method(method, json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void registrationAuthenticationAndIsolation() throws Exception {
        assertThat(request("GET", "/health/", null, null, null).statusCode()).isEqualTo(200);
        assertThat(request("GET", "/lista", null, null, null).statusCode()).isEqualTo(401);
        assertThat(request("GET", "/user", null, null, null).statusCode()).isIn(401, 403);
        String a = "{\"login\":\"alice\",\"name\":\"Alice\",\"password\":\"senha-a\"}";
        String b = "{\"login\":\"bob\",\"name\":\"Bob\",\"password\":\"senha-b\"}";
        HttpResponse<String> registration = request("POST", "/user", null, null, a);
        assertThat(registration.statusCode()).isEqualTo(201);
        assertThat(registration.body()).doesNotContain("password", "senha-a");
        assertThat(request("POST", "/user", null, null, a).statusCode()).isEqualTo(409);
        assertThat(request("POST", "/user", null, null, b).statusCode()).isEqualTo(201);
        assertThat(request("POST", "/user", null, null, "{\"login\":\"josé\",\"name\":\"José\",\"password\":\"ação\"}").statusCode()).isEqualTo(201);
        assertThat(request("GET", "/user/me", "josé", "ação", null).statusCode()).isEqualTo(200);
        assertThat(users.findByLogin("alice").getPassword()).startsWith("$2").doesNotContain("senha-a");
        assertThat(mongo.getCollection("user").listIndexes().into(new java.util.ArrayList<>()))
                .anyMatch(index -> index.get("key", org.bson.Document.class).containsKey("login")
                        && Boolean.TRUE.equals(index.getBoolean("unique")));
        assertThat(request("GET", "/user/me", "alice", "wrong", null).statusCode()).isEqualTo(401);
        assertThat(request("GET", "/user/me", "alice", "senha-a", null).body()).doesNotContain("password", "senha-a");
        assertThat(request("GET", "/user/alice", "alice", "senha-a", null).statusCode()).isIn(401, 403);

        String list = "{\"nome\":\"compras\",\"produtos\":[],\"comentario\":\"nota\",\"ownerId\":\"fake\"}";
        mongo.save(new Lista("legacy", "lista antiga", java.util.List.of(), ""));
        assertThat(request("GET", "/lista/legacy", "alice", "senha-a", null).statusCode()).isEqualTo(404);
        HttpResponse<String> created = request("POST", "/lista", "alice", "senha-a", list);
        assertThat(created.statusCode()).isEqualTo(200);
        assertThat(created.body()).doesNotContain("ownerId", "fake");
        Matcher matcher = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(created.body());
        assertThat(matcher.find()).isTrue();
        String id = matcher.group(1);
        assertThat(request("GET", "/lista", "alice", "senha-a", null).body()).contains("compras");
        assertThat(request("GET", "/lista", "bob", "senha-b", null).body()).doesNotContain("compras");
        assertThat(request("GET", "/lista/" + id, "bob", "senha-b", null).statusCode()).isEqualTo(404);
        String update = "{\"id\":\"" + id + "\",\"nome\":\"alterado\",\"produtos\":[],\"comentario\":\"\"}";
        assertThat(request("POST", "/lista", "bob", "senha-b", update).statusCode()).isEqualTo(400);
        assertThat(request("PUT", "/lista", "bob", "senha-b", update).statusCode()).isEqualTo(404);
        assertThat(request("DELETE", "/lista/" + id, "bob", "senha-b", null).statusCode()).isEqualTo(404);
        assertThat(request("DELETE", "/lista", "bob", "senha-b", update).statusCode()).isEqualTo(405);
        assertThat(request("PUT", "/lista", "alice", "senha-a", update).statusCode()).isEqualTo(200);
        assertThat(request("GET", "/lista/" + id, "alice", "senha-a", null).body()).contains("alterado");
        assertThat(request("DELETE", "/lista/" + id, "alice", "senha-a", null).statusCode()).isEqualTo(200);
        assertThat(request("GET", "/lista/" + id, "alice", "senha-a", null).statusCode()).isEqualTo(404);
    }
}
