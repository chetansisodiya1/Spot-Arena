package com.papermarket.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CreateTagRequest {
    @NotBlank
    @Size(min = 1, max = 24)
    public String name;

    @NotBlank
    @Pattern(regexp = "^#?([0-9a-fA-F]{3}|[0-9a-fA-F]{6})$")
    public String color;
}
