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
    @Field(type = FieldType.Object)
    @jakarta.validation.Valid
    private TimeRanges monday;
    @Field(type = FieldType.Object)
    @jakarta.validation.Valid
    private TimeRanges tuesday;
    @Field(type = FieldType.Object)
    @jakarta.validation.Valid
    private TimeRanges wednesday;
    @Field(type = FieldType.Object)
    @jakarta.validation.Valid
    private TimeRanges thursday;
    @Field(type = FieldType.Object)
    @jakarta.validation.Valid
    private TimeRanges friday;
    @Field(type = FieldType.Object)
    @jakarta.validation.Valid
    private TimeRanges saturday;
    @Field(type = FieldType.Object)
    @jakarta.validation.Valid
    private TimeRanges sunday;
}
