package com.bikeandbids.listing.dto;

import com.bikeandbids.listing.model.MediaType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AddListingMediaRequest(
        @NotNull(message = "Media type is required")
        MediaType mediaType,

        @NotBlank(message = "Media URL is required")
        @Size(max = 512)
        String url,

        @Min(0)
        int sortOrder
) {
}
