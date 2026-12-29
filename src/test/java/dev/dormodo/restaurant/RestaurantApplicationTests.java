package dev.dormodo.restaurant;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.UUID;
import javax.imageio.ImageIO;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("photos")
class RestaurantApplicationTests {
    @TempDir static Path root;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry config) {
        config.add("app.storage.location", root::toString);
    }

    @Test void uploadRequiresAuthentication() throws Exception {
        mvc.perform(multipart("/api/photos").file("file", new byte[]{1}))
                .andExpect(status().isUnauthorized());
    }

    @Test void downloadRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/photos/sample.jpg")).andExpect(status().isUnauthorized());
    }

    @Test void rejectsNonImage() throws Exception {
        mvc.perform(multipart("/api/photos").file("file", new byte[]{1,2,3}).with(jwt()))
                .andExpect(status().isBadRequest());
    }

    @Test void rejectsEmptyUpload() throws Exception {
        mvc.perform(multipart("/api/photos").file("file", new byte[0]).with(jwt()))
                .andExpect(status().isBadRequest());
    }

    @Test void missingImage() throws Exception {
        mvc.perform(get("/api/photos/" + UUID.randomUUID() + ".png").with(jwt()))
                .andExpect(status().isNotFound());
    }

    @Test void pngRoundTrip() throws Exception { roundTrip("png", "image/png"); }
    @Test void jpegRoundTrip() throws Exception { roundTrip("jpg", "image/jpeg"); }

    private void roundTrip(String format, String contentType) throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(3, 3, BufferedImage.TYPE_INT_RGB), format, out);
        var image = new MockMultipartFile("file", "input", contentType, out.toByteArray());
        var result = mvc.perform(multipart("/api/photos").file(image).with(jwt()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.uploadDate").exists())
                .andReturn();
        String file = mapper.readTree(result.getResponse().getContentAsByteArray()).get("url").asText();
        mvc.perform(get("/api/photos/" + file).with(jwt()))
                .andExpect(status().isOk()).andExpect(content().contentType(contentType))
                .andExpect(content().bytes(out.toByteArray()));
    }
}
