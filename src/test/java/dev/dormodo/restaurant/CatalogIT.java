package dev.dormodo.restaurant;

import com.fasterxml.jackson.databind.*;
import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.PortBinding;
import com.github.dockerjava.api.model.Ports;
import org.jsoup.Jsoup;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.*;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.junit.jupiter.*;

import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("demo")
@Testcontainers
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogIT {
    static final ObjectMapper json = new ObjectMapper();
    static final String password = UUID.randomUUID().toString();
    static final String realm = "/realms/restaurant-review";
    @LocalServerPort int port;

    static GenericContainer<?> container(String image,int port,String path) {
        return new GenericContainer<>(image).withExposedPorts(port)
                .withCreateContainerCmdModifier(c -> c.getHostConfig().withPortBindings(
                        new PortBinding(Ports.Binding.bindIp("127.0.0.1"),new ExposedPort(port))))
                .waitingFor(Wait.forHttp(path).forStatusCode(200)).withStartupTimeout(Duration.ofMinutes(3));
    }

    static byte[] testRealm() {
        try {
            var config = (com.fasterxml.jackson.databind.node.ObjectNode)json.readTree(
                    Files.readString(Path.of("dev/restaurant-realm.json")));
            var users = config.putArray("users");
            for (var name : List.of("owner","guest")) {
                users.addObject().put("username",name).put("enabled",true).put("emailVerified",true)
                        .put("firstName",name).put("lastName","Tester").put("email",name+"@example.org")
                        .putArray("credentials").addObject().put("type","password").put("value",password)
                        .put("temporary",false);
            }
            return json.writeValueAsBytes(config);
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    @Container static final GenericContainer<?> elastic = container(
            "docker.elastic.co/elasticsearch/elasticsearch:8.12.0",9200,"/")
            .withEnv("discovery.type","single-node").withEnv("xpack.security.enabled","false")
            .withEnv("ES_JAVA_OPTS","-Xms256m -Xmx256m");
    @Container static final GenericContainer<?> keycloak = container(
            "quay.io/keycloak/keycloak:23.0",8080,realm)
            .withEnv("JAVA_OPTS_APPEND","-Xmx384m")
            .withCopyToContainer(Transferable.of(testRealm()),"/opt/keycloak/data/import/test-realm.json")
            .withCommand("start-dev","--import-realm");

    static String issuer() { return "http://localhost:"+keycloak.getMappedPort(8080)+realm; }

    @DynamicPropertySource
    static void config(DynamicPropertyRegistry r) {
        r.add("spring.elasticsearch.uris",()->"http://localhost:"+elastic.getMappedPort(9200));
        r.add("spring.security.oauth2.resourceserver.jwt.issuer-uri",CatalogIT::issuer);
    }

    static String login(String name) throws Exception {
        var browser = HttpClient.newBuilder().cookieHandler(new CookieManager(null,CookiePolicy.ACCEPT_ALL)).build();
        String verifier = UUID.randomUUID()+"-"+UUID.randomUUID();
        String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(
                MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(UTF_8)));
        String base = issuer()+"/protocol/openid-connect/";
        String client = "client_id=restaurant-review-app&redirect_uri=http%3A%2F%2Flocalhost%3A3000%2F";
        var form = browser.send(HttpRequest.newBuilder(URI.create(base+"auth?"+client+
                "&response_type=code&scope=openid&code_challenge_method=S256&code_challenge="+challenge))
                .build(),HttpResponse.BodyHandlers.ofString());
        String action = Jsoup.parse(form.body()).selectFirst("#kc-form-login").attr("action");
        assertTrue(action.startsWith(issuer()+"/"));
        var response = submit(browser,action,"username="+name+"&password="+password);
        assertEquals(302,response.statusCode());
        String query = URI.create(response.headers().firstValue("Location").orElseThrow()).getRawQuery();
        String code = Arrays.stream(query.split("&")).filter(s->s.startsWith("code=")).findFirst().orElseThrow();
        var tokens = submit(browser,base+"token",client+"&grant_type=authorization_code&"+code+"&code_verifier="+verifier);
        assertEquals(200,tokens.statusCode());
        return json.readTree(tokens.body()).get("access_token").asText();
    }

    static HttpResponse<String> submit(HttpClient client,String url,String data) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type","application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(data)).build(),HttpResponse.BodyHandlers.ofString());
    }

    final HttpClient http = HttpClient.newHttpClient();
    JsonNode request(String method,String path,String token,String body,int expected) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path))
                .header("Content-Type","application/json").method(method,HttpRequest.BodyPublishers.ofString(body));
        if (token!=null) req.header("Authorization","Bearer "+token);
        var res = http.send(req.build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(expected,res.statusCode(),method+" "+path);
        return json.readTree(res.body());
    }

    @Test void catalogLifecycle() throws Exception {
        String root = "/api/restaurants";
        assertTrue(request("GET","/v3/api-docs",null,"",200).path("paths").has(root));
        String body = """
                {"name":"Nile","cuisineType":"Egyptian","address":{"city":"Cairo"},
                 "operatingHours":{"monday":{"openTime":"09:00","closeTime":"20:00"}},
                 "geoLocation":{"latitude":30,"longitude":31}}
                """;
        request("POST",root,null,body,401);
        String owner = login("owner"), guest = login("guest");
        assertEquals(6,request("GET",root,null,"",200).path("content").size());
        var invalid = request("POST",root,owner,"{}",400);
        assertTrue(invalid.path("fields").has("name"));
        assertTrue(invalid.path("fields").has("address"));
        request("GET",root+"?order=nearest",null,"",400);
        request("GET",root+"?order=unknown",null,"",400);
        String item = root+"/"+request("POST",root,owner,body,201).get("id").asText();
        request("PUT",item,guest,body,403);
        request("PUT",item,owner,body.replace("Nile","Delta"),200);
        String reviews = item+"/reviews";
        String review = """
                {"content":"Delicious","rating":4}
                """;
        request("POST",reviews,guest,review.replace("4","6"),400);
        String entry = reviews+"/"+request("POST",reviews,guest,review,201).get("id").asText();
        request("PUT",entry,owner,review,403);
        request("DELETE",entry,owner,"",403);
        request("PUT",entry,guest,review.replace("4","5"),200);
        assertEquals(5,request("GET",entry,null,"",200).get("rating").asInt());
        request("POST",reviews,owner,review,201);
        assertEquals(4.5,request("GET",item,null,"",200).get("averageRating").asDouble());
        assertEquals(4,request("GET",reviews+"?sort=rating,asc&size=1",null,"",200)
                .get("content").get(0).get("rating").asInt());
        String query = root+"?q=Delta&minRating=4&longitude=31&radius=5&latitude=";
        assertEquals(1,request("GET",query+"30",null,"",200).get("content").size());
        assertEquals(0,request("GET",query+"40",null,"",200).get("content").size());
        request("GET",root+"?radius=1",null,"",400);
        String other = root+"/"+request("POST",root,guest,
                body.replace("Nile","Palms").replace("30,","30.05,"),201).get("id").asText();
        assertEquals("Delta",request("GET",root+"?order=rating&latitude=30&longitude=31&radius=10",null,"",200)
                .path("content").get(0).path("name").asText());
        assertEquals("Palms",request("GET",root+"?order=nearest&latitude=30.05&longitude=31&radius=10",null,"",200)
                .path("content").get(0).path("name").asText());
        request("DELETE",other,guest,"",204);
        request("DELETE",entry,guest,"",204);
        assertEquals(4,request("GET",item,null,"",200).get("averageRating").asInt());
        request("DELETE",item,guest,"",403);
        request("DELETE",item,owner,"",204);
        request("GET",item,null,"",404);
    }
}
