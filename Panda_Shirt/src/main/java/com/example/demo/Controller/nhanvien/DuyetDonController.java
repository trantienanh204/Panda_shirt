package com.example.demo.Controller.nhanvien;

import com.example.demo.entity.*;
import com.example.demo.respository.TaiKhoanRepo;
import com.example.demo.respository.nhanVien.DonHangRepository;
import com.example.demo.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/panda/nhanvien/duyetdon")
public class DuyetDonController {
    @Autowired
    DonHangRepository donHangRepository;
    @Autowired
    DonHangService donHangService;
    @Autowired
    HDCTService hdctService;
    @Autowired
    SanPhamService sanPhamService;
    @Autowired
    private TaiKhoanRepo accounts;
    private static final String ORDER_LIST = "redirect:/panda/nhanvien/duyetdon/hienthi";

    @GetMapping("/hienthi")
    public String hienthi(@RequestParam(value = "page", defaultValue = "0") int page,
                          @RequestParam(value = "mahd", required = false) String mahd,
                          @RequestParam(value = "tenkh", required = false) String tenkh,
                          @RequestParam(value = "Date", required = false)
                          @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate Date,
                          @RequestParam(value = "trangThai", required = false, defaultValue = "Chờ duyệt") String trangThai,
                          Model model) {
        String role = "nhanvien"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);
        if (page < 0) {
            page = 0;
        }
        Page<DonHang> listDH = donHangService.hienThiDH(page, mahd, tenkh, Date, trangThai);
        model.addAttribute("totalPage", listDH.getTotalPages());
        model.addAttribute("currentPage", page);
        model.addAttribute("listcd", listDH.getContent());
        model.addAttribute("mahd", mahd);
        model.addAttribute("tenkh", tenkh);
        model.addAttribute("Date", Date);
        model.addAttribute("trangThai", trangThai);
        model.addAttribute("pageSize", listDH.getSize());
        return "/nhanvien/DuyetDon";
    }

    @GetMapping("/hienthi/daduyet")
    public String hienthi2(@RequestParam(value = "page", defaultValue = "0") int page,
                           @RequestParam(value = "mahd", required = false) String mahd,
                           @RequestParam(value = "tennv", required = false) String tennv,
                           @RequestParam(value = "tenkh", required = false) String tenkh,
                           @RequestParam(value = "Date", required = false)
                           @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate Date,
                           @RequestParam(value = "trangThai", required = false, defaultValue = "Đã duyệt") String trangThai,
                           Model model) {
        String role = "nhanvien"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);
        if (page < 0) {
            page = 0;
        }
        Page<DonHang> listDH = donHangService.hienThiDH(page, mahd, tenkh, Date, trangThai);
        model.addAttribute("totalPage", listDH.getTotalPages());
        model.addAttribute("currentPage", page);
        model.addAttribute("listcd", listDH.getContent());
        model.addAttribute("mahd", mahd);

//        model.addAttribute("tennv", tennv);
        model.addAttribute("trangThai", trangThai);

        model.addAttribute("tenkh", tenkh);
        model.addAttribute("tenkh", tenkh);
        model.addAttribute("Date", Date);
        model.addAttribute("trangThai", trangThai);
        model.addAttribute("pageSize", listDH.getSize());
        return "/nhanvien/DuyetDon";
    }

    @GetMapping("/hienthi/danggiao")
    public String hienthi4(@RequestParam(value = "page", defaultValue = "0") int page,
                           @RequestParam(value = "mahd", required = false) String mahd,
                           @RequestParam(value = "tennv", required = false) String tennv,
                           @RequestParam(value = "tenkh", required = false) String tenkh,
                           @RequestParam(value = "Date", required = false)
                           @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate Date,
                           @RequestParam(value = "trangThai", required = false, defaultValue = "Đang giao") String trangThai,
                           Model model) {
        String role = "nhanvien"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);
        if (page < 0) {
            page = 0;
        }
        Page<DonHang> listDH = donHangService.hienThiDH(page, mahd, tenkh, Date, trangThai);
        model.addAttribute("totalPage", listDH.getTotalPages());
        model.addAttribute("currentPage", page);
        model.addAttribute("listcd", listDH.getContent());
        model.addAttribute("mahd", mahd);
        model.addAttribute("tenkh", tenkh);
        model.addAttribute("Date", Date);
        model.addAttribute("trangThai", trangThai);
        model.addAttribute("pageSize", listDH.getSize());
        return "/nhanvien/DuyetDon";
    }

    @GetMapping("/hienthi/hoanthanh")
    public String hienthi5(@RequestParam(value = "page", defaultValue = "0") int page,
                           @RequestParam(value = "mahd", required = false) String mahd,
                           @RequestParam(value = "tennv", required = false) String tennv,
                           @RequestParam(value = "tenkh", required = false) String tenkh,
                           @RequestParam(value = "Date", required = false)
                           @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate Date,
                           @RequestParam(value = "trangThai", required = false, defaultValue = "Hoàn thành") String trangThai,
                           Model model) {
        String role = "nhanvien"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);
        if (page < 0) {
            page = 0;
        }
        Page<DonHang> listDH = donHangService.hienThiDH(page, mahd, tenkh, Date, trangThai);
        model.addAttribute("totalPage", listDH.getTotalPages());
        model.addAttribute("currentPage", page);
        model.addAttribute("listcd", listDH.getContent());
        model.addAttribute("mahd", mahd);
        model.addAttribute("tenkh", tenkh);
        model.addAttribute("Date", Date);
        model.addAttribute("trangThai", trangThai);
        model.addAttribute("pageSize", listDH.getSize());
        return "/nhanvien/DuyetDon";
    }

    @GetMapping("/hienthi/dahuy")
    public String hienthi3(@RequestParam(value = "page", defaultValue = "0") int page,
                           @RequestParam(value = "mahd", required = false) String mahd,
                           @RequestParam(value = "tennv", required = false) String tennv,
                           @RequestParam(value = "tenkh", required = false) String tenkh,
                           @RequestParam(value = "Date", required = false)
                           @DateTimeFormat(pattern = "dd-MM-yyyy") LocalDate Date,
                           @RequestParam(value = "trangThai", required = false, defaultValue = "Đã hủy") String trangThai,
                           Model model,
                           @AuthenticationPrincipal UserDetails userDetails) {
        String role = "nhanvien"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);
        if (page < 0) {
            page = 0;
        }


        Page<DonHang> listDH = donHangService.hienThiDH(page, mahd, tenkh, Date, trangThai);

        model.addAttribute("totalPage", listDH.getTotalPages());
        model.addAttribute("currentPage", page);
        model.addAttribute("listcd", listDH.getContent());
        model.addAttribute("mahd", mahd);
        model.addAttribute("tennv", tennv);
        model.addAttribute("tenkh", tenkh);
        model.addAttribute("Date", Date);
        model.addAttribute("trangThai", trangThai);
        model.addAttribute("pageSize", listDH.getSize());
        return "/nhanvien/DuyetDon";
    }

    @GetMapping("/update/{id}")
    public String detailDH(@PathVariable Integer id, Model model) {
        String role = "nhanvien"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);

        DonHang donHang = donHangRepository.getReferenceById(id);
        model.addAttribute("DonHang", donHang);

        List<HoaDonCT> hoaDonCT = hdctService.findID(donHang.getHoaDon().getId());
        model.addAttribute("listhdct", hoaDonCT);

        List<SanPhamChiTiet> sanPhamChiTiet = hoaDonCT.stream()
                .map(hdct -> sanPhamService.Listtimkiemspct(hdct.getSanPhamChiTiet().getId()))
                .collect(Collectors.toList());
        model.addAttribute("listsp", sanPhamChiTiet);
        return "/nhanvien/Update/DuyetDonUpdate";
    }

    @GetMapping("/update2/{id}")
    public String detailDH2(@PathVariable Integer id, Model model) {
        String role = "nhanvien"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);
        model.addAttribute("DonHang", new Voucher());

        DonHang donHang = donHangRepository.getReferenceById(id);
        model.addAttribute("DonHang", donHang);
        List<HoaDonCT> hoaDonCT = hdctService.findID(donHang.getHoaDon().getId());
        model.addAttribute("listhdct", hoaDonCT);
        List<SanPhamChiTiet> sanPhamChiTiet = hoaDonCT.stream()
                .map(hdct -> sanPhamService.Listtimkiemspct(hdct.getSanPhamChiTiet().getId()))
                .collect(Collectors.toList());
        model.addAttribute("listsp", sanPhamChiTiet);
        return "/nhanvien/Update/DuyetDonUpdate2";
    }

    @GetMapping("/update3/{id}")
    public String detailDH3(@PathVariable Integer id, Model model) {
        String role = "nhanvien"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);
        model.addAttribute("DonHang", new Voucher());

        DonHang donHang = donHangRepository.getReferenceById(id);
        model.addAttribute("DonHang", donHang);
        List<HoaDonCT> hoaDonCT = hdctService.findID(donHang.getHoaDon().getId());
        model.addAttribute("listhdct", hoaDonCT);
        List<SanPhamChiTiet> sanPhamChiTiet = hoaDonCT.stream()
                .map(hdct -> sanPhamService.Listtimkiemspct(hdct.getSanPhamChiTiet().getId()))
                .collect(Collectors.toList());
        model.addAttribute("listsp", sanPhamChiTiet);
        return "/nhanvien/Update/DuyetDonUpdate3";
    }

    private NhanVien staff(UserDetails principal) {
        TaiKhoan account = accounts.findByTenDangNhap(principal.getUsername());
        return account == null ? null : account.getNhanVien();
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/dongy/{id}")
    public String dongy(@PathVariable int id, @AuthenticationPrincipal UserDetails principal) {
        NhanVien staff = staff(principal);
        if (staff == null) {
            return "redirect:/panda/login";
        }
        donHangService.approve(id, staff);
        return ORDER_LIST;
    }

    @PostMapping("/xacnhan/{id}")
    public String xacnhan(@PathVariable int id) {
        donHangService.ship(id);
        return ORDER_LIST;
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/dagiao/{id}")
    public String dagiao(@PathVariable int id, @AuthenticationPrincipal UserDetails principal) {
        if (staff(principal) == null) {
            return "redirect:/panda/login";
        }
        donHangService.complete(id);
        return ORDER_LIST;
    }

    @PostMapping("/tuchoi")
    public String tuchoi(@RequestParam String lydohuy, @RequestParam int id,
                         @AuthenticationPrincipal UserDetails principal) {
        NhanVien staff = staff(principal);
        if (staff == null) {
            return "redirect:/panda/login";
        }
        donHangService.reject(id, staff, lydohuy);
        return ORDER_LIST;
    }

    @ExceptionHandler(IllegalStateException.class)
    public String orderError(IllegalStateException ex, RedirectAttributes attributes) {
        attributes.addFlashAttribute("errorMessage", ex.getMessage());
        return ORDER_LIST;
    }

    @GetMapping("/detail/{id}")
    public String detail(@PathVariable Integer id, Model model) {
        String role = "nhanvien"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);
        model.addAttribute("DonHang", new Voucher());
        DonHang donHang = donHangRepository.getReferenceById(id);
        model.addAttribute("DonHang", donHang);
        List<HoaDonCT> hoaDonCT = hdctService.findID(donHang.getHoaDon().getId());
        model.addAttribute("listhdct", hoaDonCT);
        List<SanPhamChiTiet> sanPhamChiTiet = hoaDonCT.stream()
                .map(hdct -> sanPhamService.Listtimkiemspct(hdct.getSanPhamChiTiet().getId()))
                .collect(Collectors.toList());
        model.addAttribute("listsp", sanPhamChiTiet);
        return "/nhanvien/Update/DuyetDonDetal";
    }

    @GetMapping("/chitietdonhang/{id}")
    public String detailDHCT(@PathVariable Integer id, Model model) {
        String role = "nhanvien"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);

        DonHang donHang = donHangRepository.getReferenceById(id);
        model.addAttribute("DonHang", donHang);

        List<HoaDonCT> hoaDonCT = hdctService.findID(donHang.getHoaDon().getId());
        model.addAttribute("listhdct", hoaDonCT);

        List<SanPhamChiTiet> sanPhamChiTiet = hoaDonCT.stream()
                .map(hdct -> sanPhamService.Listtimkiemspct(hdct.getSanPhamChiTiet().getId()))
                .collect(Collectors.toList());
        model.addAttribute("listsp", sanPhamChiTiet);
        return "/khachhang/ChiTietDonHang";
    }
}
