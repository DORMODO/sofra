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
public class Address {
    @Field(type = FieldType.Keyword)
    @jakarta.validation.constraints.Size(max=140)
    private String streetNumber;
    @Field(type = FieldType.Text)
    @jakarta.validation.constraints.Size(max=140)
    private String streetName;
    @Field(type = FieldType.Keyword)
    @jakarta.validation.constraints.Size(max=140)
    private String unit;
    @Field(type = FieldType.Keyword)
    @jakarta.validation.constraints.NotBlank
    @jakarta.validation.constraints.Size(max=140)
    private String city;
    @Field(type = FieldType.Keyword)
    @jakarta.validation.constraints.Size(max=140)
    private String state;
    @Field(type = FieldType.Keyword)
    @jakarta.validation.constraints.Size(max=140)
    private String postalCode;
    @Field(type = FieldType.Keyword)
    @jakarta.validation.constraints.Size(max=140)
    private String country;
}
