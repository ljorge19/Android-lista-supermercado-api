package android.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import android.api.model.User;
import android.api.persistence.UserRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT)
class IntegrationTest {
    private static final MongoServer MONGO = new MongoServer(new MemoryBackend());
    private static final String URI_VALUE = MONGO.bindAndGetConnectionString() + "/testdb";

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("MONGODB_URI", () -> URI_VALUE);
        registry.add("PORT", () -> "0");
    }

    @AfterAll
    static void shutdown() {
        MONGO.shutdownNow();
    }

    @Autowired MongoTemplate mongo;
    @Autowired UserRepository users;
    @LocalServerPort int port;

    @Test
    void fullApplicationUsesMongoUriAndPersistsUser() throws Exception {
        assertThat(mongo.getDb().getName()).isEqualTo("testdb");
        users.save(new User("test-login", "Test", "fake-test-value"));
        assertThat(users.findByLogin("test-login").getName()).isEqualTo("Test");
        assertThat(mongo.getCollection("user").listIndexes().into(new java.util.ArrayList<>()))
                .noneMatch(index -> index.get("key", org.bson.Document.class).containsKey("login"));
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/health/"))
                .GET().build();
        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"status\":\"Ok\"");
    }
}
