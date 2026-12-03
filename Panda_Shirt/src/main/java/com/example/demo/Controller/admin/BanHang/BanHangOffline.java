
package com.example.demo.Controller.admin.BanHang;

import com.example.demo.DTO.HoaDonCTDTO;
import com.example.demo.DTO.NhanVienDTO;
import com.example.demo.DTO.TaiKhoanDTO;
import com.example.demo.entity.*;
import com.example.demo.respository.*;
import com.example.demo.respository.nhanVien.DonHangRepository;
import com.example.demo.service.TaiKhoanService;
import com.example.demo.services.BanHangService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import org.springframework.transaction.annotation.Transactional;
import com.example.demo.service.GioHangService;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/panda/banhangoffline")
public class BanHangOffline {

    @Autowired
    HoaDonRepository hoaDonRepository;
    @Autowired
    SanPhamChiTietRepository sanPhamChiTietRepository;
    @Autowired
    BanHangService banHangService;
    @Autowired
    HoaDonCTRepository hoaDonCTRepository;
    @Autowired
    VoucherRepository voucherRepository;
    @Autowired
    KhachHangRepository khachHangRepository;
    @Autowired
    TaiKhoanService taiKhoanService;
    @Autowired
    DonHangRepository donHangRepository;


    @GetMapping("/hienthi")
    public String show(Model model) {
        String role = "nhanvien";
        model.addAttribute("role", role);
        List<HoaDon> hoaDon = hoaDonRepository.findHoaDonsWithNullId();
        List<Voucher> voucher = voucherRepository.findAll();
        List<SanPhamChiTiet> spct = sanPhamChiTietRepository.findAll();
        List<Voucher> validVouchers = new ArrayList<>();
        List<KhachHang> listkh = khachHangRepository.timkhachhang();
        for (Voucher v : voucher) {
            try {
                int soLuong = Integer.parseInt(v.getSoLuong());
                if (soLuong > 0) {
                    validVouchers.add(v);
                }
            } catch (NumberFormatException e) {
                System.out.println("Lỗi : " + v.getMa());
            }
        }
        spct.forEach(sp -> {
            SanPham sanPham = sp.getSanPham();
            if (sanPham != null && sanPham.getAnhsp() != null) {
                String base64Image = Base64.getEncoder().encodeToString(sanPham.getAnhsp());
                sanPham.setBase64Image(base64Image);
            }
        });
        model.addAttribute("hoaDons", hoaDon);
        model.addAttribute("lsvoucher", validVouchers);
        model.addAttribute("lsspct", spct);
        model.addAttribute("listkh", listkh);
        return "admin/BanHang/BanHangOffline";
    }

    @GetMapping()
    public String hienthi(Model model) {
        String role = "nhanvien"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);
        List<HoaDon> hoaDon = hoaDonRepository.findHoaDonsWithNullId();
        List<Voucher> voucher = voucherRepository.findAll();
        List<SanPhamChiTiet> spct = sanPhamChiTietRepository.findAll();
        List<Voucher> validVouchers = new ArrayList<>();
        List<KhachHang> listkh = khachHangRepository.timkhachhang();
        for (Voucher v : voucher) {
            try {
                int soLuong = Integer.parseInt(v.getSoLuong());
                if (soLuong > 0) {
                    validVouchers.add(v);
                }
            } catch (NumberFormatException e) {
                System.out.println("Lỗi : " + v.getMa());
            }
        }
        List<HoaDon> hoaDonMax = hoaDonRepository.findHoaDonsDesc();
        int id;
        if (hoaDonMax != null && !hoaDonMax.isEmpty()) {
            id = hoaDonMax.get(0).getId();
        } else {
            id = 1;
        }
        model.addAttribute("hoaDons", hoaDon);
        model.addAttribute("lsvoucher", validVouchers);
        model.addAttribute("lsspct", spct);
        model.addAttribute("listkh", listkh);
        if (hoaDonMax == null || hoaDonMax.size() == 0) {
            return "admin/BanHang/BanHangOffline";
        } else {
            return "redirect:/panda/banhangoffline/muahang/" + id;
        }

    }

    @GetMapping("/timkiem")
    @ResponseBody
    public List<String> getSuggestions() {
        return sanPhamChiTietRepository.findAll().stream()
                .map(sp -> String.format("%s - %s - %s - %s",
                        sp.getSanPham().getMasp(),
                        sp.getSanPham().getTensp(),
                        sp.getMauSac().getTen(),
                        sp.getKichThuoc().getTen()))
                .collect(Collectors.toList());
    }

    @GetMapping("/search")
    public ResponseEntity<List<String>> searchSanPham(@RequestParam("keyword") String keyword) {
        List<String> results = new ArrayList<>();
        try {
            results = banHangService.findByTenSanPham(keyword).stream()
                    .filter(sp -> sp.getSanPham() != null && sp.getMauSac() != null
                            && sp.getKichThuoc() != null && sp.getSoluongsanpham() > 0)
                    .map(sp -> {
                        String base64Image = "";
                        if (sp.getSanPham().getAnhsp() != null) {
                            base64Image = Base64.getEncoder().encodeToString(sp.getSanPham().getAnhsp());
                        }
                        return String.format("%s - %s - %s - %s - %s - %s - %s - %s",
                                sp.getId(),
                                sp.getSanPham().getTensp(),
                                sp.getMauSac().getTen(),
                                sp.getKichThuoc().getTen(),
                                sp.getDongia(),
                                sp.getSanPham().getChatLieu().getTenChatLieu(),
                                sp.getSoluongsanpham(),
                                base64Image
                        );
                    })
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return ResponseEntity.ok(results);
    }

    @GetMapping("/searchkh")
    public ResponseEntity<List<String>> searchkhachhang(@RequestParam("keyword") String keyword) {
        List<String> results = new ArrayList<>();
        try {
            results = banHangService.findBysdt(keyword).stream()
                    .filter(kh -> kh.getTenkhachhang() != null && kh.getMakhachhang() != null && kh.getSdt() != null)
                    .map(sp -> String.format("%s - %s - %s - %s ",
                            sp.getId(),
                            sp.getMakhachhang(),
                            sp.getTenkhachhang(),
                            sp.getSdt()
                    ))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return ResponseEntity.ok(results);
    }

    @GetMapping("/muahang/{id}")
    public String muahang(@PathVariable(value = "id",required = false) int idhoadon, Model model) {
        HoaDon lshd = hoaDonRepository.findById(idhoadon).orElse(null);
        if (lshd == null || lshd.getKhachHang() != null || lshd.getNhanVien() != null || lshd.getTrangthai() != 0)
            return "redirect:/panda/banhangoffline";
        List<HoaDonCT> hoaDonCTList = hoaDonCTRepository.findhoadonct(idhoadon);
        BigDecimal tt = hoaDonCTRepository.TongTienByHoaDonId(idhoadon);
        DecimalFormat decimalFormat = new DecimalFormat("#,###.00");
        String tongTien = decimalFormat.format(tt);
        String thanhtien = decimalFormat.format(tt);
        model.addAttribute("tongTien", tongTien);
        model.addAttribute("tongtien", tt);
        model.addAttribute("thanhtien", thanhtien);
        model.addAttribute("thanhTien", tt);
        model.addAttribute("hoaDonCTList", hoaDonCTList);
        model.addAttribute("idhoadon", idhoadon);
        model.addAttribute("mahd", lshd.getMahoadon());
        return "forward:/panda/banhangoffline/hienthi";
    }

    @GetMapping("/find")
    @ResponseBody
    public List<String> getfindten(@RequestParam("keyword") String keyword) {
        System.out.println("keyword: " + keyword);
        List<String> suggestions = new ArrayList<>();
        try {
            suggestions = banHangService.findByTenSanPham(keyword).stream()
                    .filter(sp -> sp.getSanPham() != null && sp.getMauSac() != null && sp.getKichThuoc() != null)
                    .map(sp -> String.format("%s - %s - %s - %s - %s",
                            sp.getId(),
                            sp.getSanPham().getTensp(),
                            sp.getMauSac().getTen(),
                            sp.getKichThuoc().getTen(),
                            sp.getDongia()
                    ))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
        }
        return suggestions;
    }

    @GetMapping("/hoadon")
    public ResponseEntity<List<HoaDon>> getEmptyHoaDons() {
        List<HoaDon> hoaDons = hoaDonRepository.findHoaDonsWithNullId();
        return ResponseEntity.ok(hoaDons);
    }

    @PostMapping("/taohd")
    @Transactional
    public ResponseEntity<?> taohoadon() {
        HoaDon invoice = new HoaDon();
        invoice.setNgaytao(LocalDate.now());
        invoice.setLanin(0);
        hoaDonRepository.saveAndFlush(invoice);
        invoice.setMahoadon("HDQ" + Integer.toString(invoice.getId(), 36).toUpperCase(Locale.ROOT));
        return ResponseEntity.ok(Map.of("mahoadon", invoice.getMahoadon(), "id", invoice.getId()));
    }

    private HoaDon draft(int id) {
        return hoaDonRepository.lockDraft(id)
                .orElseThrow(() -> new IllegalArgumentException("Hóa đơn không tồn tại hoặc đã thanh toán."));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Object invalidInvoice(IllegalArgumentException ex, HttpServletRequest request, RedirectAttributes flash) {
        if (request.getRequestURI().endsWith("/thanhtoan")) {
            String id = request.getParameter("idhoadon");
            flash.addFlashAttribute("loi", ex.getMessage());
            String path = id != null && id.matches("[1-9][0-9]*") ? "/muahang/" + id : "";
            return new org.springframework.web.servlet.ModelAndView("redirect:/panda/banhangoffline" + path);
        }
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage(), "error", ex.getMessage()));
    }

    @PostMapping({"/taohdct", "/taohdctqr"})
    @Transactional
    public ResponseEntity<?> addLine(@RequestParam int idhoadon, @RequestBody HoaDonCTDTO dto) {
        HoaDon invoice = draft(idhoadon);
        SanPhamChiTiet product = dto.getIdSanPhamCT() == null
                ? sanPhamChiTietRepository.findByMaspct(dto.getMaspct())
                : sanPhamChiTietRepository.findById(dto.getIdSanPhamCT()).orElse(null);
        if (product == null) throw new IllegalArgumentException("Không tìm thấy sản phẩm.");
        HoaDonCT line = hoaDonCTRepository.findByHoaDonIdAndSanPhamId(idhoadon, product.getId());
        if (line == null) {
            line = new HoaDonCT();
            line.setHoaDon(invoice);
            line.setSanPhamChiTiet(product);
            line.setNgaytao(LocalDate.now());
        }
        int added = dto.getSoLuong() == null ? 1 : dto.getSoLuong();
        if (added <= 0) throw new IllegalArgumentException("Số lượng phải lớn hơn 0.");
        setQuantity(line, (long) line.getSoluong() + added);
        hoaDonCTRepository.save(line);
        return ResponseEntity.ok(Map.of("message", "Đã thêm sản phẩm."));
    }

    private void setQuantity(HoaDonCT line, long quantity) {
        SanPhamChiTiet product = line.getSanPhamChiTiet();
        if (quantity <= 0 || product.getSoluongsanpham() == null || quantity > product.getSoluongsanpham()
                || !Double.isFinite(product.getDongia()) || product.getDongia() <= 0)
            throw new IllegalArgumentException("Giá bán hoặc số lượng sản phẩm không hợp lệ.");
        line.setSoluong((int) quantity);
        line.setDongia(BigDecimal.valueOf(product.getDongia()));
        line.setTongtien(line.getDongia().multiply(BigDecimal.valueOf(quantity)));
    }

    private HoaDonCT draftLine(int invoiceId, int lineId) {
        draft(invoiceId);
        return hoaDonCTRepository.findById(lineId).filter(line -> line.getHoaDon().getId() == invoiceId)
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không thuộc hóa đơn đang mở."));
    }

    @PostMapping("/update")
    @Transactional
    public ResponseEntity<?> updateProduct(@RequestParam int idhoadon, @RequestBody HoaDonCTDTO dto) {
        if (dto.getIdHoadon() == null || dto.getSoLuong() == null)
            throw new IllegalArgumentException("Thiếu sản phẩm hoặc số lượng.");
        setQuantity(draftLine(idhoadon, dto.getIdHoadon()), dto.getSoLuong());
        return ResponseEntity.ok("Cập nhật thành công.");
    }

    @GetMapping("/chonkh")
    public ResponseEntity<Map<String, String>> chonkh(@RequestParam(value = "id", defaultValue = "0") Integer id,
                                                      Model model) {
        Map<String, String> response = new HashMap<>();
        KhachHang kh = khachHangRepository.findById(id).orElse(null);
        if (kh == null) return ResponseEntity.notFound().build();
        response.put("tenkh", kh.getTenkhachhang());
        response.put("id", String.valueOf(kh.getId()));
        response.put("sdt", kh.getSdt());

        response.put("diachi", kh.getDiachi() != null ? kh.getDiachi() :"Trống");

        response.put("idTinhThanhPho", kh.getTinhtp() != null ? kh.getTinhtp() : "");
        response.put("idQuanHuyen", kh.getQuanhuyen() != null ? kh.getQuanhuyen() : "");
        response.put("idXaPhuong", kh.getXaphuong() != null ? kh.getXaphuong() : "");
        response.put("tentinh", kh.getTentinh() != null ? kh.getTentinh() : "");
        response.put("tenhuyen", kh.getTenhuyen() != null ? kh.getTenhuyen() : "");
        response.put("tenxa", kh.getTenxa() != null ? kh.getTenxa() : "");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/selectvc")
    public ResponseEntity<?> chonVoucher(@RequestParam String id, @RequestParam int idhoadon) {
        BigDecimal total = hoaDonCTRepository.TongTienByHoaDonId(idhoadon);
        Voucher voucher = voucherRepository.findByMa(id).filter(v -> GioHangService.validVoucher(v, total))
                .orElseThrow(() -> new IllegalArgumentException("Voucher không áp dụng cho hóa đơn này."));
        BigDecimal payable = GioHangService.payable(total, voucher);
        return ResponseEntity.ok(Map.of("thanhtien", new DecimalFormat("#,##0.00").format(payable),
                "thanhTien", payable, "tt", total, "mavocher", voucher.getMa(), "idvoucher", voucher.getId(),
                "mucgiam", voucher.getMucGiam() + (voucher.isLoai() ? " %" : " VND")));
    }

    @PostMapping("/delete")
    @Transactional
    public ResponseEntity<?> deleteHoaDonCT(@RequestParam int idhoadon, @RequestParam int idHoaDonCT) {
        hoaDonCTRepository.delete(draftLine(idhoadon, idHoaDonCT));
        return ResponseEntity.ok("Xóa thành công");
    }

    @PostMapping("/thanhtoan")
    @Transactional
    public String thanhtoan(@RequestParam int idhoadon, @RequestParam(required = false) Integer idvoucher,
                            @RequestParam(defaultValue = "") String sdt, @RequestParam String giaohang,
                            @RequestParam(defaultValue = "") String diachicuthe, @RequestParam(defaultValue = "") String ghichu,
                            @RequestParam(defaultValue = "Khách lẻ") String tenkh,
                            @RequestParam(value = "checkbox-tt", defaultValue = "1") String checkbox,
                            RedirectAttributes flash, @AuthenticationPrincipal UserDetails principal) {
        HoaDon invoice = draft(idhoadon);
        boolean delivery = "1".equals(giaohang);
        if ((!sdt.isBlank() && !sdt.matches("0[0-9]{9}")) || (delivery && (sdt.isBlank() || diachicuthe.isBlank())))
            throw new IllegalArgumentException("Vui lòng kiểm tra số điện thoại và địa chỉ giao hàng.");
        var account = taiKhoanService.findByTenDangNhap(principal.getUsername());
        if (account == null || account.getNhanVienDTO() == null) throw new IllegalArgumentException("Không tìm thấy nhân viên.");
        List<HoaDonCT> lines = hoaDonCTRepository.findhoadonct(idhoadon);
        if (lines.isEmpty()) throw new IllegalArgumentException("Hóa đơn chưa có sản phẩm.");
        BigDecimal total = BigDecimal.ZERO;
        for (HoaDonCT line : lines) {
            int quantity = line.getSoluong();
            if (quantity <= 0 || line.getDongia() == null || line.getDongia().signum() <= 0
                    || sanPhamChiTietRepository.adjustStock(line.getSanPhamChiTiet().getId(), -quantity) != 1)
                throw new IllegalArgumentException("Giá hoặc tồn kho đã thay đổi. Vui lòng kiểm tra lại hóa đơn.");
            line.setTongtien(line.getDongia().multiply(BigDecimal.valueOf(quantity)));
            total = total.add(line.getTongtien());
        }
        KhachHang customer = sdt.isBlank() ? null : khachHangRepository.findBySdt(sdt);
        if (!sdt.isBlank() && customer == null) {
            customer = new KhachHang();
            customer.setMakhachhang("KH" + UUID.randomUUID().toString().substring(0, 6));
            customer.setTenkhachhang(tenkh);
            customer.setSdt(sdt);
            customer.setDiachi(diachicuthe);
            customer.setTrangthai(1);
            customer.setTinhtrang(true);
            customer.setDelete(true);
            khachHangRepository.save(customer);
        }
        Voucher voucher = null;
        if (idvoucher != null && idvoucher > 0) {
            voucher = voucherRepository.lockForSale(idvoucher)
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy voucher."));
            if (!GioHangService.validVoucher(voucher, total)
                    || (!voucher.isLoaikhachhang() && customer == null)
                    || (customer != null && hoaDonRepository.checkmavoucher(idvoucher, customer.getId())))
                throw new IllegalArgumentException("Voucher không áp dụng cho hóa đơn này.");
            voucher.setSoLuong(String.valueOf(Integer.parseInt(voucher.getSoLuong()) - 1));
            invoice.setGiagiam(voucher.getMucGiam() + (voucher.isLoai() ? " %" : " VNĐ"));
        }
        NhanVien employee = mapToNhanvien(account.getNhanVienDTO());
        invoice.setNhanVien(employee);
        invoice.setKhachHang(customer);
        invoice.setVoucher(voucher);
        invoice.setThanhtien(GioHangService.payable(total, voucher));
        invoice.setTongtien(total);
        invoice.setTrangthai(1);
        invoice.setNgaymua(LocalDate.now());
        invoice.setGhiChu(ghichu);
        invoice.setSdt(sdt);
        invoice.setDiaChi(diachicuthe);
        invoice.setTttt(delivery && !"0".equals(checkbox) ? 1 : 0);
        invoice.setHinhthucmuahang(false);

        DonHang order = new DonHang();
        order.setHoaDon(invoice);
        order.setNhanVien(employee);
        order.setKhachHang(customer);
        order.setDiaChi(diachicuthe);
        order.setGhiChu(ghichu);
        order.setTongtien(invoice.getThanhtien());
        order.setSdt(sdt);
        order.setNgaytao(LocalDate.now());
        order.setHinhthuc(1);
        order.setTrangThai(delivery ? "Đã duyệt" : "Hoàn thành");
        order.setTrangthaioffline(delivery && "0".equals(checkbox));
        donHangRepository.save(order);
        flash.addFlashAttribute("message", "Thanh toán thành công");
        return "redirect:/panda/banhangoffline";
    }

    private NhanVien mapToNhanvien(NhanVienDTO dto) {
        NhanVien nhanVien = new NhanVien();
        nhanVien.setId(dto.getId());
        nhanVien.setManhanvien(dto.getManhanvien());
        nhanVien.setTennhanvien(dto.getTennhanvien());
        return nhanVien;
    }
}


