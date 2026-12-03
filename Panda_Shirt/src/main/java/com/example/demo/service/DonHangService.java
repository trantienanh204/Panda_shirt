package com.example.demo.service;

import com.example.demo.entity.DonHang;
import com.example.demo.entity.HoaDon;
import com.example.demo.entity.HoaDonCT;
import com.example.demo.entity.NhanVien;
import com.example.demo.respository.SanPhamChiTietRepository;
import com.example.demo.respository.VoucherRepository;
import com.example.demo.respository.nhanVien.DonHangRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;


@Service
public class DonHangService {
    @Autowired
    DonHangRepository donHangRepository;
    @Autowired
    SanPhamChiTietRepository products;
    @Autowired
    VoucherRepository vouchers;
    private final int size = 10;


    public Page<DonHang> hienThiDH(int page, String mahd,
//
                                   String tenkh, LocalDate Date, String trangThai) {

        if (page < 0) {
            throw new IllegalArgumentException("Chỉ số trang không được nhỏ hơn số không");
        }
        Sort sort = Sort.by(Sort.Direction.ASC, "id");
        Pageable pageable = PageRequest.of(page, size, sort);

        return donHangRepository.findByMaAndTenAndDH(mahd,  tenkh,Date, trangThai, pageable);

    }


        public List<DonHang> findByKhachHangId(int khachHangId) {
            return donHangRepository.findByKhachHangId(khachHangId);
        }



    public DonHang findID(Integer id) {
        return donHangRepository.findById(id).orElse(null);
    }

    @Transactional
    public void approve(int id, NhanVien staff) {
        DonHang order = requireState(id, "Chờ duyệt");
        adjustStock(order.getHoaDon(), false);
        order.setNhanVien(staff);
        order.getHoaDon().setNhanVien(staff);
        order.setTrangThai("Đã duyệt");
    }

    @Transactional
    public void ship(int id) {
        requireState(id, "Đã duyệt").setTrangThai("Đang giao");
    }

    @Transactional
    public void complete(int id) {
        DonHang order = requireState(id, "Đang giao");
        order.setTrangThai("Hoàn thành");
        order.getHoaDon().setTttt(0);
    }

    @Transactional
    public void reject(int id, NhanVien staff, String reason) {
        if (reason == null || reason.isBlank() || reason.strip().length() > 225) {
            throw new IllegalStateException("Vui lòng nhập lý do hủy đơn từ 1 đến 225 ký tự.");
        }
        DonHang order = requireState(id, "Chờ duyệt", "Đã duyệt", "Đang giao");
        HoaDon invoice = order.getHoaDon();
        if (!"Chờ duyệt".equals(order.getTrangThai())) {
            adjustStock(invoice, true);
        }
        if (invoice.getVoucher() != null && vouchers.returnOne(invoice.getVoucher().getId()) != 1) {
            throw new IllegalStateException("Không thể hoàn lại lượt sử dụng voucher.");
        }
        invoice.setNhanVien(staff);
        invoice.setTrangthai(0);
        order.setLydohuy(reason.strip());
        order.setTrangThai("Đã hủy");
    }

    private DonHang requireState(int id, String... allowed) {
        DonHang order = donHangRepository.lockOrder(id)
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy đơn hàng."));
        for (String state : allowed) {
            if (state.equals(order.getTrangThai())) {
                return order;
            }
        }
        throw new IllegalStateException("Trạng thái hiện tại của đơn hàng không cho phép thao tác này.");
    }

    private void adjustStock(HoaDon invoice, boolean restore) {
        // Take product locks in the same order across concurrent orders.
        Map<Integer, Integer> quantities = new TreeMap<>();
        for (HoaDonCT line : invoice.getChiTietHoaDons()) {
            if (line.getSanPhamChiTiet() == null || line.getSoluong() <= 0) {
                throw new IllegalStateException("Chi tiết đơn hàng không hợp lệ.");
            }
            quantities.merge(line.getSanPhamChiTiet().getId(), line.getSoluong(), Math::addExact);
        }
        if (quantities.isEmpty()) {
            throw new IllegalStateException("Đơn hàng chưa có sản phẩm.");
        }
        quantities.forEach((productId, quantity) -> {
            if (products.adjustStock(productId, restore ? quantity : -quantity) != 1) {
                throw new IllegalStateException("Không thể cập nhật số lượng tồn kho của sản phẩm #" + productId + ".");
            }
        });
    }
}
