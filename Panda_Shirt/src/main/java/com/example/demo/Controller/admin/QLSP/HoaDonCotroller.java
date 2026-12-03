package com.example.demo.Controller.admin.QLSP;

import com.example.demo.entity.HoaDon;
import com.example.demo.entity.HoaDonCT;
import com.example.demo.entity.KhachHang;
import com.example.demo.entity.NhanVien;
import com.example.demo.respository.*;
import com.example.demo.service.HoaDonService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/panda/hoadon")
public class HoaDonCotroller {

    @Autowired
    HoaDonCTRepository hoaDonCTRepository;
    @Autowired
    HoaDonService hoaDonService;
    @Autowired
    SanPhamChiTietRepository sanPhamChiTietRepository;
    @Autowired
    HoaDonRepository hoaDonRepository;
    @Autowired
    nhanvienRepository nhanvien;
    @Autowired
    KhachHangRepository khachHangRepository;

    @ModelAttribute("listnhanvien")
    List<NhanVien> getnv (){return nhanvien.findAll();}

    @ModelAttribute("listkhachhang")
    List<KhachHang> getkh (){return khachHangRepository.findAll();}

    @GetMapping
    public String hienthi(@RequestParam(value = "page", defaultValue = "0") int page,
                          @RequestParam(value = "mahd", required = false) String mahd,
                          @RequestParam(value = "nv", required = false) String nv,
                          @RequestParam(value = "tenkh", required = false) String tenkh,
                          @RequestParam(value = "trangThai", required = false) Integer trangThai,
                          Model model){
        String role = "admin"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);

        if (page < 0) {
            page = 0;
        }
        Page<HoaDon> listHD = hoaDonService.hienThiHD(page,mahd, nv , tenkh, trangThai);
        model.addAttribute("totalPage", listHD.getTotalPages());
        model.addAttribute("currentPage", page);
        model.addAttribute("lshd",listHD.getContent());
        model.addAttribute("mahd", mahd);
        model.addAttribute("nv", nv);
        model.addAttribute("tenkh", tenkh);
        model.addAttribute("trangThai", trangThai);
        model.addAttribute("pageSize", listHD.getSize());
        List<HoaDonCT> listhdct = hoaDonCTRepository.findAll();
        model.addAttribute("listhdct",listhdct);
        return "/admin/HoaDon/HoaDon";
    }
    @GetMapping("/chitiet")
    public String chiTietHoaDon(@RequestParam("id") Integer id, Model model) {
        List<HoaDonCT> hoaDonCT = hoaDonCTRepository.findhoadonct(id);
        HoaDon hd = hoaDonRepository.finid(id);
        model.addAttribute("hoaDonCTs", hoaDonCT);
        model.addAttribute("hd", hd.getMahoadon());
        model.addAttribute("hoadon", hd);
        HoaDon HD = hoaDonRepository.findById(id).orElse(null);
        model.addAttribute("giagiam",HD);
        System.out.println(hd.getMahoadon());
        return "/admin/HoaDon/HoaDon::hdct"; // Trả về fragment HTML
    }

    @GetMapping("update")
    public String formupdate(@RequestParam("id") int id,Model model){
        String role = "admin"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);
        model.addAttribute("hoadon",hoaDonRepository.findById(id).get());
        return "admin/HoaDon/UPDATE/UpdateHd";
    }

    @PostMapping("update")
    public String update(@ModelAttribute("hoadon")HoaDon hoaDon, Model model){
        String role = "admin"; //Hoặc lấy giá trị role từ session hoặc service
        model.addAttribute("role", role);
        hoaDon.setTrangthai(1);
        hoaDonRepository.save(hoaDon);
        return "redirect:/panda/hoadon";
    }

    @GetMapping("import")
    public String importpdf(@RequestParam(value = "id", defaultValue = "1") int id, Model model) {
        HoaDon invoice = hoaDonRepository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("invoice", invoice);
        model.addAttribute("hoadonct", hoaDonCTRepository.findhoadonct(id));
        return "pdf";
    }



//        @ResponseBody
//        @GetMapping("testA")
//        public Map<String, Object> testA(
//                @RequestParam(value = "page", defaultValue = "0") int page,
//                @RequestParam(value = "size", defaultValue = "10") int size,
//                @RequestParam(value = "mahd", required = false) String mahd,
//                @RequestParam(value = "sdt", required = false) String sdt,
//                @RequestParam(value = "tenkh", required = false) String tenkh,
//                @RequestParam(value = "trangThai", required = false) Integer trangThai) {
//            Page<HoaDon> listHD = hoaDonService.hienThiHD(page, mahd, sdt, tenkh, trangThai);
//            Map<String, Object> response = new HashMap<>();
//            response.put("totalPages", listHD.getTotalPages());
//            response.put("content", listHD.getContent());
//
//            return response;
//        }



}
