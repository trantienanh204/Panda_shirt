package com.example.demo.Controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/panda")
public class VaiTroController {
    @GetMapping("/vaitro")
    public String vaitro(){
        return "VaiTro";
    }
    @PostMapping("/chia_role")
    public String switchRole(@RequestParam("role") String role, Model model) {
        model.addAttribute("role", role);
        // Điều hướng tới các trang tương ứng với từng role
        if ("admin".equals(role)) {
            return "redirect:/panda/hienthi"; // Admin: chuyển đến trang sản phẩm
        }  else if ("nhanvien".equals(role)) {
            return "redirect:/panda/banhangoffline/hienthi"; // Nhân viên: chuyển đến bán hàng tại quầy
        } else {
            return "redirect:/panda/trangchu"; // Trường hợp không xác định, quay về trang chủ
        }
    }
}
