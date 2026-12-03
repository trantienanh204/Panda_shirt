package com.example.demo.Controller.giohang;

import com.example.demo.entity.GioHang;
import com.example.demo.entity.KhachHang;
import com.example.demo.entity.SanPhamChiTiet;
import com.example.demo.respository.SanPhamChiTietRepository;
import com.example.demo.respository.VoucherRepository;
import com.example.demo.service.GioHangService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.*;

@Controller
@RequestMapping("/panda/giohang")
@RequiredArgsConstructor
public class GioHangController {
    private final GioHangService cart;
    private final SanPhamChiTietRepository products;
    private final VoucherRepository vouchers;
    private final ObjectMapper mapper;

    @PostMapping("/add")
    @ResponseBody
    public String addToCart(Principal principal, @RequestParam int sanPhamChiTietId, @RequestParam int quantity) {
        cart.addToCart(cart.customer(principal.getName()).getId(), sanPhamChiTietId, quantity);
        return "Sản phẩm đã được thêm vào giỏ hàng.";
    }

    @GetMapping("/findSanPhamChiTietId")
    @ResponseBody
    public Integer findSanPhamChiTietId(@RequestParam Integer sizeId, @RequestParam Integer colorId,
                                        @RequestParam Integer productId) {
        SanPhamChiTiet product = products.findBySizeIdColorIdAndProductId(sizeId, colorId, productId);
        return product == null ? null : product.getId();
    }

    record QuantityRequest(int gioHangId, int quantity) {}
    record CartRow(int gioHangId) {}
    record Selection(List<Integer> selectedItems) {}

    @PostMapping("/updateQuantity")
    @ResponseBody
    public Map<String, Double> updateQuantity(@RequestBody QuantityRequest row, Principal principal) {
        return Map.of("newPrice", cart.updateQuantity(cart.customer(principal.getName()).getId(), row.gioHangId(), row.quantity()));
    }

    @PostMapping("/delete")
    @ResponseBody
    public String deleteFromCart(@RequestBody CartRow row, Principal principal) {
        cart.deleteFromCart(cart.customer(principal.getName()).getId(), row.gioHangId());
        return "Sản phẩm đã được xóa khỏi giỏ hàng.";
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> invalidCart(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }

    @GetMapping("/thanhtoan")
    public String checkout(Model model, Principal principal, RedirectAttributes flash) {
        KhachHang customer = cart.customer(principal.getName());
        List<Integer> ids = cart.getCartItems(customer.getId()).stream().map(GioHang::getId).toList();
        return preview(model, customer, ids, flash);
    }

    @PostMapping("/thanhtoan")
    public String selectedCheckout(@RequestParam String selectedItems, Model model, Principal principal,
                                   RedirectAttributes flash) throws JsonProcessingException {
        Integer[] ids;
        try {
            ids = mapper.readValue(selectedItems, Integer[].class);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Danh sách sản phẩm không hợp lệ.");
        }
        return preview(model, cart.customer(principal.getName()), ids == null ? List.of() : Arrays.asList(ids), flash);
    }

    private String preview(Model model, KhachHang customer, List<Integer> ids, RedirectAttributes flash) {
        List<GioHang> items;
        try {
            items = cart.selectedItems(customer.getId(), ids);
        } catch (IllegalArgumentException ex) {
            flash.addFlashAttribute("message", ex.getMessage());
            return "redirect:/panda/giohang";
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        for (GioHang item : items) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", item.getId());
            row.put("sanPhamChiTiet", item.getSanPhamChiTiet());
            row.put("soluong", item.getSoluong());
            byte[] image = item.getSanPhamChiTiet().getSanPham().getAnhsp();
            row.put("anhspBase64", image == null ? null : Base64.getEncoder().encodeToString(image));
            rows.add(row);
        }
        BigDecimal subtotal = GioHangService.subtotal(items);
        model.addAttribute("listvc", vouchers.findByTrangThaiAndLoaikhachhang(1, true).stream()
                .filter(v -> GioHangService.eligible(v, subtotal)).toList());
        model.addAttribute("cartItems", rows);
        model.addAttribute("khachHang", customer);
        model.addAttribute("totalAmount", subtotal);
        model.addAttribute("selectedItems", ids);
        return "khachhang/ThanhToan";
    }

    @GetMapping("/checkQuantity")
    @ResponseBody
    public Map<String, Object> checkQuantity(@RequestParam Integer sizeId, @RequestParam Integer colorId,
                                             @RequestParam Integer productId) {
        return cart.checkQuantity(sizeId, colorId, productId);
    }

    @PostMapping("/checkInventory")
    @ResponseBody
    public Map<String, Boolean> checkInventory(@RequestBody Selection selection, Principal principal) {
        int id = cart.customer(principal.getName()).getId();
        try {
            cart.selectedItems(id, selection.selectedItems());
            return Map.of("valid", true);
        } catch (IllegalArgumentException ex) {
            return Map.of("valid", false);
        }
    }
}


