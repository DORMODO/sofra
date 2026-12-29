package dev.dormodo.restaurant.controllers;

import dev.dormodo.restaurant.domain.dtos.PhotoDto;
import dev.dormodo.restaurant.domain.entities.Photo;
import dev.dormodo.restaurant.mappers.PhotoMapper;
import dev.dormodo.restaurant.services.PhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ExceptionHandler;

@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearer")
@org.springframework.context.annotation.Profile("!render")
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/photos")
public class PhotoController {
    private final PhotoMapper photoMapper;
    private final PhotoService photoService;

    @PostMapping
    public PhotoDto uploadPhoto(@RequestParam("file") MultipartFile file) throws IOException {
        Photo savedPhoto = photoService.uploadPhoto(file);
        return photoMapper.toDto(savedPhoto);
    }

    @GetMapping("/{filename}")
    public ResponseEntity<Resource> getPhoto(@PathVariable String filename) {
        return photoService.getPhotoAsResource(filename)
                .map(resource -> ResponseEntity.ok()
                        .contentType(filename.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
                        .body(resource))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Void> invalidImage() {
        return ResponseEntity.badRequest().build();
    }
}
