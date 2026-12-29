package dev.dormodo.restaurant.mappers;

import dev.dormodo.restaurant.domain.dtos.PhotoDto;
import dev.dormodo.restaurant.domain.entities.Photo;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedSourcePolicy = ReportingPolicy.IGNORE)
public interface PhotoMapper {
    PhotoDto toDto(Photo photo);
}
