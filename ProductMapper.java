package vn.iotstar.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import vn.iotstar.dto.ProductDTO;
import vn.iotstar.entity.Product;

@Component
@RequiredArgsConstructor
public class ProductMapper {

    private final ProductImageMapper imageMapper;

    public ProductDTO toDTO(Product entity) {
        return ProductDTO.builder()
                .id(entity.getId())
                .name(entity.getName())
                .price(entity.getPrice())
                .quantity(entity.getQuantity())
                .description(entity.getDescription())
                .images(entity.getImages().stream().map(imageMapper::toDTO).toList())
                .build();
    }

    public Product toEntity(ProductDTO dto) {
        Product product = new Product();
        updateEntity(dto, product);
        return product;
    }

    public void updateEntity(ProductDTO dto, Product entity) {
        entity.setName(dto.getName().trim());
        entity.setPrice(dto.getPrice());
        entity.setQuantity(dto.getQuantity());
        entity.setDescription(dto.getDescription());
    }
}
