package dev.dormodo.restaurant.services;

import dev.dormodo.restaurant.domain.entities.Photo;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Optional;

public interface PhotoService {
    Photo uploadPhoto(MultipartFile file) throws IOException;

    Optional<Resource> getPhotoAsResource(String id);
}
