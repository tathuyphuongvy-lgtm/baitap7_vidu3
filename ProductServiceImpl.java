package vn.iotstar.services.impl;

import java.time.LocalDateTime;
import java.util.List;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import vn.iotstar.dto.ProductDTO;
import vn.iotstar.entity.Product;
import vn.iotstar.entity.ProductImage;
import vn.iotstar.mapper.ProductMapper;
import vn.iotstar.repository.ProductImageRepository;
import vn.iotstar.repository.ProductRepository;
import vn.iotstar.services.ImageStorage;
import vn.iotstar.services.ProductService;

@Service
@Transactional
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final ProductImageRepository imageRepository;
    private final ProductMapper productMapper;
    private final ImageStorage imageStorage;

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> findAll(String keyword, int page, int size) {
        Page<Product> products = findProductPage(keyword, page, size);
        if (products.getTotalPages() > 0 && page >= products.getTotalPages()) {
            products = findProductPage(keyword, products.getTotalPages() - 1, size);
        }
        return products.map(productMapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public ProductDTO findById(Long id) {
        return productRepository.findById(id)
                .map(productMapper::toDTO)
                .orElseThrow(this::notFound);
    }

    @Override
    public ProductDTO create(ProductDTO dto) {
        Product product = productMapper.toEntity(dto);
        saveImages(product, dto.getImageFiles());
        return productMapper.toDTO(productRepository.saveAndFlush(product));
    }

    @Override
    public ProductDTO update(Long id, ProductDTO dto) {
        Product product = productRepository.findForUpdate(id).orElseThrow(this::notFound);
        productMapper.updateEntity(dto, product);
        saveImages(product, dto.getImageFiles());
        productRepository.flush();
        return productMapper.toDTO(product);
    }

    @Override
    public void delete(Long id) {
        Product product = productRepository.findForUpdate(id).orElseThrow(this::notFound);
        for (ProductImage image : product.getImages()) {
            imageStorage.deleteAfterCommit(image.getImageUrl());
        }
        productRepository.delete(product);
    }

    @Override
    public Long deleteImage(Long imageId) {
        Long productId = imageRepository.findProductId(imageId).orElseThrow(this::imageNotFound);
        Product product = productRepository.findForUpdate(productId).orElseThrow(this::notFound);
        List<ProductImage> images = product.getImages();
        ProductImage image = images.stream()
                .filter(candidate -> candidate.getId().equals(imageId))
                .findFirst()
                .orElseThrow(this::imageNotFound);

        images.remove(image);
        if (image.isPrimary() && !images.isEmpty()) {
            images.getFirst().setPrimary(true);
        }
        for (int order = 0; order < images.size(); order++) {
            images.get(order).setDisplayOrder(order);
        }
        imageStorage.deleteAfterCommit(image.getImageUrl());
        return productId;
    }

    private void saveImages(Product product, List<MultipartFile> files) {
        if (files == null) {
            return;
        }
        List<ProductImage> images = product.getImages();
        for (MultipartFile file : files) {
            if (file.isEmpty()) {
                continue;
            }
            String filename = imageStorage.save(file);
            images.add(ProductImage.builder()
                    .product(product)
                    .imageUrl(filename)
                    .primary(images.isEmpty())
                    .displayOrder(images.size())
                    .createdAt(LocalDateTime.now())
                    .build());
        }
    }

    private Page<Product> findProductPage(String keyword, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("id").descending());
        if (keyword == null || keyword.isBlank()) {
            return productRepository.findAll(pageable);
        }
        return productRepository.findByNameContainingIgnoreCase(keyword.trim(), pageable);
    }

    private ResponseStatusException imageNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy hình ảnh");
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm");
    }
}
