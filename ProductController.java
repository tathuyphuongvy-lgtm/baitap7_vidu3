package vn.iotstar.controllers;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.iotstar.dto.ProductDTO;
import vn.iotstar.services.ProductService;
import vn.iotstar.services.ServiceImageException;

@Controller
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @InitBinder("product")
    void bindProductFields(WebDataBinder binder) {
        binder.setAllowedFields("name", "price", "quantity", "description", "imageFiles");
    }

    @GetMapping
    public String listProducts(@RequestParam(defaultValue = "") String keyword,
                               @RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "5") int size,
                               Model model) {
        int pageSize = Math.clamp(size, 1, 100);
        int pageIndex = Math.clamp(page, 0, Integer.MAX_VALUE / pageSize);
        Page<ProductDTO> products = productService.findAll(keyword, pageIndex, pageSize);
        model.addAttribute("products", products);
        model.addAttribute("keyword", keyword);
        model.addAttribute("size", pageSize);
        model.addAttribute("firstPageLink", Math.max(0, products.getNumber() - 2));
        model.addAttribute("lastPageLink", Math.min(products.getTotalPages() - 1, products.getNumber() + 2));
        return "products/list";
    }

    @GetMapping("/create")
    public String createForm(Model model) {
        model.addAttribute("product", new ProductDTO());
        return showForm(model, "Thêm sản phẩm");
    }

    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String create(@Valid @ModelAttribute("product") ProductDTO dto, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                productService.create(dto);
                redirect.addFlashAttribute("success", "Đã thêm sản phẩm.");
                return "redirect:/products";
            } catch (ServiceImageException ex) {
                result.rejectValue("imageFiles", "image.invalid", ex.getMessage());
            }
        }
        return showForm(model, "Thêm sản phẩm");
    }

    @GetMapping("/edit/{id}")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("product", productService.findById(id));
        return showForm(model, "Cập nhật sản phẩm");
    }

    @PostMapping(value = "/edit/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public String update(@PathVariable Long id, @Valid @ModelAttribute("product") ProductDTO dto,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                productService.update(id, dto);
                redirect.addFlashAttribute("success", "Đã cập nhật sản phẩm.");
                return "redirect:/products";
            } catch (ServiceImageException ex) {
                result.rejectValue("imageFiles", "image.invalid", ex.getMessage());
            }
        }
        dto.setId(id);
        dto.setImages(productService.findById(id).getImages());
        return showForm(model, "Cập nhật sản phẩm");
    }

    @PostMapping("/delete/{id}")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        productService.delete(id);
        redirect.addFlashAttribute("success", "Đã xóa sản phẩm.");
        return "redirect:/products";
    }

    @PostMapping("/image/delete/{imageId}")
    public String deleteImage(@PathVariable Long imageId, RedirectAttributes redirect) {
        Long productId = productService.deleteImage(imageId);
        redirect.addFlashAttribute("success", "Đã xóa ảnh sản phẩm.");
        return "redirect:/products/edit/" + productId;
    }

    private String showForm(Model model, String title) {
        model.addAttribute("formTitle", title);
        return "products/form";
    }
}
