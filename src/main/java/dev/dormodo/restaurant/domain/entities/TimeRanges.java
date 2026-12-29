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
public class TimeRanges {
    @Field(type = FieldType.Keyword)
    @jakarta.validation.constraints.NotNull
    @jakarta.validation.constraints.Pattern(regexp="([01][0-9]|2[0-3]):[0-5][0-9]")
    private String openTime;

    @Field(type = FieldType.Keyword)
    @jakarta.validation.constraints.NotNull
    @jakarta.validation.constraints.Pattern(regexp="([01][0-9]|2[0-3]):[0-5][0-9]")
    private String closeTime;
}
