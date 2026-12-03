package com.example.demo.Controller.doimatkhau;

import com.example.demo.entity.TaiKhoan;
import com.example.demo.service.QuenmatkhauService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;

@Controller
@RequestMapping("/panda")
@RequiredArgsConstructor
public class doimatkhauController {
    private final QuenmatkhauService accounts;
    private final PasswordEncoder passwords;

    @GetMapping("/doimatkhau")
    public String doimatkhauform() {
        return "doimatkhau/doimatkhau";
    }

    @PostMapping("/doimatkhau")
    public String doimatkhau(Principal principal, @RequestParam("matkhaucu") String current,
                             @RequestParam("matkhaumoi") String replacement,
                             @RequestParam("nhaplaiMatKhauMoi") String confirmation, Model model) {
        TaiKhoan account = accounts.timkiemnhanvien(principal.getName());
        if (account == null || !passwords.matches(current, account.getMatKhau())) {
            model.addAttribute("errorMessage", "Mật khẩu cũ không đúng.");
        } else if (!QuenmatkhauService.validNewPassword(replacement)) {
            model.addAttribute("errorMessage", "Mật khẩu mới không được để trống hoặc dài quá 72 byte.");
        } else if (!replacement.equals(confirmation)) {
            model.addAttribute("errorMessage", "Mật khẩu mới không khớp.");
        } else {
            accounts.updatePassword(account, replacement);
            model.addAttribute("successMessage", "Đổi mật khẩu thành công!");
        }
        return "doimatkhau/doimatkhau";
    }
}
