package com.example.demo.service;

import com.example.demo.Controller.thanhtoanonline.VNPayService;
import com.example.demo.entity.*;
import com.example.demo.respository.HoaDonRepository;
import com.example.demo.respository.VoucherRepository;
import com.example.demo.respository.nhanVien.DonHangRepository;
import com.example.demo.respository.nhanVien.GioHangRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CheckoutService {
    private final GioHangService cart;
    private final GioHangRepository rows;
    private final HoaDonRepository invoices;
    private final DonHangRepository orders;
    private final VoucherRepository vouchers;
    private final VNPayService gateway;

    @Transactional
    public String place(String username, List<Integer> ids, String method, String code, String note, String ip) {
        return place(username, ids, method, code, note, ip, null);
    }

    @Transactional
    public String place(String username, List<Integer> ids, String method, String code, String note, String ip, String returnUrl) {
        boolean bank = "BankTransfer".equals(method);
        if (!bank && !"COD".equals(method)) throw new IllegalArgumentException("Hình thức thanh toán không hợp lệ.");
        KhachHang customer = cart.lockCart(cart.customer(username).getId());
        if (!StringUtils.hasText(customer.getTenkhachhang()) || !StringUtils.hasText(customer.getDiachi())
                || !StringUtils.hasText(customer.getSdt()))
            throw new IllegalArgumentException("Vui lòng cập nhật tên, địa chỉ và số điện thoại trước khi đặt hàng.");
        if (note.length() > 225) throw new IllegalArgumentException("Ghi chú tối đa 225 ký tự.");
        List<GioHang> items = cart.selectedItems(customer.getId(), ids);
        BigDecimal total = GioHangService.subtotal(items);
        Voucher voucher = null;
        if (StringUtils.hasText(code)) {
            voucher = vouchers.lockByMa(code).filter(v -> GioHangService.eligible(v, total))
                    .orElseThrow(() -> new IllegalArgumentException("Voucher đã hết hoặc không áp dụng cho đơn hàng."));
            voucher.setSoLuong(String.valueOf(Integer.parseInt(voucher.getSoLuong()) - 1));
        }

        var invoice = new HoaDon();
        LocalDate today = LocalDate.now();
        invoice.setKhachHang(customer);
        invoice.setTongtien(total);
        invoice.setThanhtien(GioHangService.payable(total, voucher));
        invoice.setNgaytao(today);
        invoice.setNgaymua(today);
        invoice.setHinhthucmuahang(true);
        invoice.setTrangthai(bank ? 0 : 1);
        invoice.setTttt(1);
        invoice.setLanin(0);
        invoice.setDiaChi(customer.getDiachi());
        invoice.setSdt(customer.getSdt());
        invoice.setGhiChu(note);
        invoice.setActive(true);
        invoice.setVoucher(voucher);
        if (voucher != null) invoice.setGiagiam(voucher.getMucGiam() + (voucher.isLoai() ? " %" : " VNĐ"));
        for (GioHang item : items) {
            var line = new HoaDonCT();
            line.setHoaDon(invoice);
            line.setSanPhamChiTiet(item.getSanPhamChiTiet());
            line.setSoluong(item.getSoluong());
            line.setDongia(BigDecimal.valueOf(item.getSanPhamChiTiet().getDongia()));
            line.setTongtien(GioHangService.lineTotal(item));
            line.setNgaytao(today);
            line.setHinhthucthanhtoan(method);
            invoice.getChiTietHoaDons().add(line);
        }
        invoices.saveAndFlush(invoice);
        invoice.setMahoadon("DH" + Integer.toString(invoice.getId(), 36).toUpperCase(java.util.Locale.ROOT));
        for (HoaDonCT line : invoice.getChiTietHoaDons())
            line.setMahoadonct("CT" + Integer.toString(line.getId(), 36).toUpperCase(java.util.Locale.ROOT));

        var order = new DonHang();
        order.setHoaDon(invoice);
        order.setKhachHang(customer);
        order.setNgaytao(today);
        order.setTongtien(invoice.getThanhtien());
        order.setDiaChi(customer.getDiachi());
        order.setSdt(customer.getSdt());
        order.setGhiChu(note);
        order.setTrangthaioffline(bank);
        order.setTrangThai(bank ? "Chờ thanh toán" : "Chờ duyệt");
        orders.save(order);
        String destination = bank ? gateway.createOrder(order.getId(), invoice.getThanhtien(), ip, returnUrl) : "/panda/trangchu";
        rows.deleteAll(items);
        return destination;
    }

    @Transactional
    public String confirm(int id, String amount, String response, String status) {
        DonHang order = orders.lockOrder(id).orElse(null);
        if (order == null || !Boolean.TRUE.equals(order.getTrangthaioffline())
                || !Boolean.TRUE.equals(order.getHoaDon().getHinhthucmuahang())) return "01";
        HoaDon invoice = order.getHoaDon();
        if (!invoice.getThanhtien().movePointRight(2).toBigIntegerExact().toString().equals(amount)) return "04";
        if (!"Chờ thanh toán".equals(order.getTrangThai())) return "02";
        if ("00".equals(response) && "00".equals(status)) {
            invoice.setTttt(0);
            invoice.setTrangthai(1);
            order.setTrangThai("Chờ duyệt");
        } else if ("02".equals(status) && response != null && !"00".equals(response)) {
            order.setTrangThai("Đã hủy");
            order.setLydohuy("Thanh toán VNPAY thất bại.");
            if (invoice.getVoucher() != null) vouchers.returnOne(invoice.getVoucher().getId());
        } else {
            return "99";
        }
        return "00";
    }
}
