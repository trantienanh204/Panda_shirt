package com.example.demo.service;

import com.example.demo.entity.GioHang;
import com.example.demo.entity.KhachHang;
import com.example.demo.entity.SanPhamChiTiet;
import com.example.demo.entity.Voucher;
import com.example.demo.respository.KhachHangRepository;
import com.example.demo.respository.SanPhamChiTietRepository;
import com.example.demo.respository.nhanVien.GioHangRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class GioHangService {
    private final GioHangRepository carts;
    private final SanPhamChiTietRepository products;
    private final KhachHangRepository customers;

    public KhachHang customer(String username) {
        return customers.findByTaiKhoan_TenDangNhap(username)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy khách hàng."));
    }

    public KhachHang lockCart(int customerId) {
        return customers.lockCartOwner(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy khách hàng."));
    }

    @Transactional
    public GioHang addToCart(int customerId, int productId, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
        KhachHang customer = lockCart(customerId);
        SanPhamChiTiet product = products.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        GioHang item = carts.findByKhachHangAndSanPhamChiTiet(customer, product).orElseGet(GioHang::new);
        long combined = (item.getSoluong() == null ? 0L : item.getSoluong().longValue()) + quantity;
        validateQuantity(product, combined);
        item.setKhachHang(customer);
        item.setSanPhamChiTiet(product);
        item.setSoluong((int) combined);
        item.setTongtien(lineTotal(item));
        return carts.save(item);
    }

    @Transactional
    public double updateQuantity(int customerId, int itemId, int quantity) {
        lockCart(customerId);
        GioHang item = ownedItem(customerId, itemId);
        validateQuantity(item.getSanPhamChiTiet(), quantity);
        item.setSoluong(quantity);
        item.setTongtien(lineTotal(item));
        return item.getTongtien().doubleValue();
    }

    @Transactional
    public void deleteFromCart(int customerId, int itemId) {
        lockCart(customerId);
        carts.delete(ownedItem(customerId, itemId));
    }

    private GioHang ownedItem(int customerId, int itemId) {
        GioHang item = carts.findByKhachHangIdAndId(customerId, itemId);
        if (item == null) throw new IllegalArgumentException("Không tìm thấy sản phẩm trong giỏ hàng.");
        return item;
    }

    public List<GioHang> getCartItems(int customerId) {
        return carts.findByKhachHangId(customerId);
    }

    public List<GioHang> selectedItems(int customerId, List<Integer> ids) {
        if (ids == null || ids.isEmpty() || ids.stream().anyMatch(java.util.Objects::isNull) || new HashSet<>(ids).size() != ids.size())
            throw new IllegalArgumentException("Danh sách sản phẩm không hợp lệ.");
        List<GioHang> items = carts.findAllByIdInAndKhachHangId(ids, customerId);
        if (items.size() != ids.size()) throw new IllegalArgumentException("Giỏ hàng đã thay đổi. Vui lòng chọn lại.");
        for (GioHang item : items) {
            validateQuantity(item.getSanPhamChiTiet(), item.getSoluong() == null ? 0 : item.getSoluong());
        }
        return items;
    }

    private static void validateQuantity(SanPhamChiTiet product, long quantity) {
        if (product.getSanPham() == null || product.getSanPham().getTrangthai() != 1 ||
                !Double.isFinite(product.getDongia()) || product.getDongia() <= 0 ||
                product.getSoluongsanpham() == null || quantity <= 0 || quantity > product.getSoluongsanpham())
            throw new IllegalArgumentException("Sản phẩm không còn bán hoặc không đủ số lượng.");
    }

    public Map<String, Object> checkQuantity(Integer sizeId, Integer colorId, Integer productId) {
        SanPhamChiTiet product = products.findByKichThuocIdAndMauSacIdAndSanPhamId(sizeId, colorId, productId);
        if (product == null || product.getSoluongsanpham() == null) return Map.of("availableQuantity", 0);
        return Map.of("availableQuantity", product.getSoluongsanpham(), "sanPhamChiTietId", product.getId());
    }

    public static BigDecimal lineTotal(GioHang item) {
        return BigDecimal.valueOf(item.getSanPhamChiTiet().getDongia()).multiply(BigDecimal.valueOf(item.getSoluong()));
    }

    public static BigDecimal subtotal(List<GioHang> items) {
        return items.stream().map(GioHangService::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public static boolean eligible(Voucher voucher, BigDecimal subtotal) {
        return voucher.isLoaikhachhang() && validVoucher(voucher, subtotal);
    }

    public static boolean validVoucher(Voucher voucher, BigDecimal subtotal) {
        LocalDate today = LocalDate.now();
        if (voucher.getTrangThai() != 1 ||
                voucher.getNgaybatdau() == null || voucher.getNgaybatdau().isAfter(today) ||
                voucher.getNgayketthuc() == null || voucher.getNgayketthuc().isBefore(today) ||
                voucher.getMucGiam() == null || voucher.getDieuKien() == null) return false;
        try {
            BigDecimal discount = new BigDecimal(voucher.getMucGiam());
            BigDecimal threshold = new BigDecimal(voucher.getDieuKien());
            return Integer.parseInt(voucher.getSoLuong()) > 0 && threshold.signum() >= 0 && subtotal.compareTo(threshold) >= 0 &&
                    discount.signum() > 0 && (!voucher.isLoai() || discount.compareTo(BigDecimal.valueOf(100)) <= 0);
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    public static BigDecimal payable(BigDecimal subtotal, Voucher voucher) {
        BigDecimal discount = BigDecimal.ZERO;
        if (voucher != null) {
            discount = new BigDecimal(voucher.getMucGiam());
            if (voucher.isLoai()) discount = subtotal.multiply(discount).movePointLeft(2);
        }
        return subtotal.subtract(discount).max(BigDecimal.ZERO).setScale(0, RoundingMode.HALF_UP);
    }
}




