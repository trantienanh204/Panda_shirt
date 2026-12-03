package com.example.demo.Controller.quenmatkhau;

import com.example.demo.entity.TaiKhoan;
import com.example.demo.service.EmailVerification;
import com.example.demo.service.QuenmatkhauService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import static com.example.demo.service.EmailVerification.PASSWORD_RESET;

@Controller
@RequestMapping("quenmatkhau")
public class quenmatkhauController {
    private final QuenmatkhauService service;

    public quenmatkhauController(QuenmatkhauService service) {
        this.service = service;
    }

    @GetMapping("/timtaikhoan")
    public String timtaikhoan() {
        return "quenmatkhau/QuenMatKhai";
    }

    @PostMapping("/guimail")
    public String guimail(@RequestParam("tentaikhoan") String email, HttpSession session, Model model) {
        PASSWORD_RESET.clear(session);
        if (!EmailVerification.validAddress(email)) {
            model.addAttribute("errorMessage", "Vui lòng nhập địa chỉ email hợp lệ.");
            return timtaikhoan();
        }
        TaiKhoan account = service.timkiemnhanvien(email);
        if (account == null) {
            model.addAttribute("errorMessage", "Không tìm thấy tài khoản với thông tin đã nhập.");
            return timtaikhoan();
        }
        return sendCode(account.getTenDangNhap(), session, model);
    }

    private String sendCode(String email, HttpSession session, Model model) {
        String code = EmailVerification.newCode();
        if (!service.sendEmail(email, code)) {
            model.addAttribute("errorMessage", "Gửi email thất bại. Vui lòng thử lại.");
            return timtaikhoan();
        }
        PASSWORD_RESET.issued(session, email, code);
        return "quenmatkhau/nhapcapcha";
    }

    @PostMapping("/guiLaiMa")
    public String guiLaiMa(HttpSession session, Model model) {
        String email = PASSWORD_RESET.pendingEmail(session);
        if (email == null) {
            return timtaikhoan();
        }
        PASSWORD_RESET.clear(session);
        return sendCode(email, session, model);
    }

    @PostMapping("/xacnhan")
    public String xacNhanOTP(@RequestParam("OTP") String code, HttpSession session, Model model) {
        if (PASSWORD_RESET.verify(session, code)) {
            return "quenmatkhau/DoiMatKhau";
        }
        model.addAttribute("errorMessage", "Mã OTP không hợp lệ hoặc đã hết hạn.");
        return PASSWORD_RESET.pendingEmail(session) == null ? timtaikhoan() : "quenmatkhau/nhapcapcha";
    }

    @PostMapping("/doimatkhau")
    public String doiMatKhau(@RequestParam("matkhaumoi") String password,
                             @RequestParam("matkhauXacNhan") String confirmation,
                             HttpSession session, Model model, RedirectAttributes redirect) {
        String email = PASSWORD_RESET.verifiedEmail(session);
        if (email == null) {
            model.addAttribute("errorMessage", "Vui lòng xác nhận email bằng mã OTP.");
            return timtaikhoan();
        }
        if (!QuenmatkhauService.validNewPassword(password)) {
            model.addAttribute("errorMessage", "Mật khẩu mới không được để trống hoặc dài quá 72 byte UTF-8.");
            return "quenmatkhau/DoiMatKhau";
        }
        if (!password.equals(confirmation)) {
            model.addAttribute("errorMessage", "Vui lòng nhập mật khẩu mới và xác nhận trùng khớp.");
            return "quenmatkhau/DoiMatKhau";
        }
        TaiKhoan account = service.timkiemnhanvien(email);
        if (account == null || !PASSWORD_RESET.consume(session, email)) {
            model.addAttribute("errorMessage", "Vui lòng xác nhận lại email.");
            return timtaikhoan();
        }
        service.updatePassword(account, password);
        redirect.addFlashAttribute("message", "Đổi mật khẩu thành công!");
        return "redirect:/panda/login";
    }
}


