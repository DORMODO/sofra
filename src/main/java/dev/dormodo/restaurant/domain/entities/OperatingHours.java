package dev.dormodo.restaurant.domain.entities;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OperatingHours {
    @Field(type = FieldType.Keyword)
    private String monday;
    @Field(type = FieldType.Keyword)
    private String tuesday;
    @Field(type = FieldType.Keyword)
    private String wednesday;
    @Field(type = FieldType.Keyword)
    private String thursday;
    @Field(type = FieldType.Keyword)
    private String friday;
    @Field(type = FieldType.Keyword)
    private String saturday;
    @Field(type = FieldType.Keyword)
    private String sunday;
}
