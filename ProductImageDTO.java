package vn.iotstar.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProductImageDTO {

    private final Long id;
    private final String imageUrl;
    private final boolean primary;
    private final int displayOrder;
}
