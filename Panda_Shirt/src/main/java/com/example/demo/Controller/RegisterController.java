package com.example.demo.Controller;


import com.example.demo.entity.ChiTietVaiTro;
import com.example.demo.entity.KhachHang;
import com.example.demo.service.EmailService;
import com.example.demo.entity.TaiKhoan;
import com.example.demo.entity.VaiTro;
import com.example.demo.respository.ChiTietVaiTroRepository;
import com.example.demo.respository.KhachHangRepository;
import com.example.demo.respository.TaiKhoanRepository;
import com.example.demo.respository.VaiTroRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.servlet.http.HttpSession;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.UUID;

import static com.example.demo.service.EmailVerification.REGISTRATION;

@Controller
@RequestMapping("/panda")
public class RegisterController {
    @Autowired
    EmailService emailService;
    @Autowired
    KhachHangRepository khachHangRepository;
    @Autowired
    TaiKhoanRepository taiKhoanRepository;
    @PersistenceContext
    EntityManager entityManager;
    @Autowired
    VaiTroRepository vaiTroRepository;
    @Autowired
    ChiTietVaiTroRepository chiTietVaiTroRepository;


    @GetMapping("/register")
    public String register(HttpSession session,Model model) {
        // Lấy email từ session
        String email = REGISTRATION.verifiedEmail(session);
        if (email == null) {
            return "redirect:/panda/verify";
        }
        // Truyền dữ liệu sang
        model.addAttribute("email", email);
        return "Register"; // Trả về tên view
    }


    @Transactional(rollbackFor = Exception.class)
    @PostMapping("/register")
    public String register(HttpSession session, Model model, RedirectAttributes redirectAttributes,
                           @RequestParam("tentaikhoan") String email, @RequestParam("tenkhachhang") String tenkhachhang, @RequestParam("sdt") String sdt ) {

        if (!email.equals(REGISTRATION.verifiedEmail(session))) {
            return "redirect:/panda/verify";
        }
        boolean hasErrors = false;
        if (taiKhoanRepository.existsByTenDangNhap(email)) {
            model.addAttribute("emailExists", "Email đã tồn tại");
            hasErrors = true;
        }
        if (khachHangRepository.existsBySdt(sdt)){
            model.addAttribute("sdtExists","Số điện thoại đã tồn tại");
            hasErrors = true;
        }
        // check trống
        if(tenkhachhang.trim().isEmpty()){
            model.addAttribute("nameEmpty","Họ tên không được để trống");
            hasErrors = true;
        }
        if(sdt.trim().isEmpty()){
            model.addAttribute("numberphoneEmpty","Số điện thoại không được để trống");
            hasErrors = true;
        }
        if (!sdt.matches("^0\\d{9}$")) {
            model.addAttribute("phoneErrors", "Số điện phải thoại bắt đầu bằng 0 và có 10 số");
            hasErrors = true;
        }
        // Nếu có lỗi, trả về trang đăng ký với thông báo lỗi
        if (hasErrors) {
            model.addAttribute("email", email);
            return "Register";
        }
        if (!REGISTRATION.consume(session, email)) {
            return "redirect:/panda/verify";
        }
        // Tạo mật khẩu ngẫu nhiên
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*()_+";
        SecureRandom random = new SecureRandom();
        int passwordLength = 8 + random.nextInt(7);
        StringBuilder password = new StringBuilder(passwordLength);

        for (int i = 0; i < passwordLength; i++) {
            int index = random.nextInt(characters.length());
            password.append(characters.charAt(index));
        }

        String plainPassword = password.toString(); // Mật khẩu chưa băm
        String hashedPassword = BCrypt.hashpw(plainPassword, BCrypt.gensalt()); // Băm mật khẩu

        // Gửi email thông báo mật khẩu cho người dùng
        String subject = "Chào mừng bạn đã tạo tài khoản tại Panda Shirt!";
        String body = "<!DOCTYPE html>" +
                "<html lang='vi'>" +
                "<head>" +
                "<meta charset='UTF-8'>" +
                "<meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                "<style>" +
                "body { font-family: Arial, sans-serif; background-color: #f4f4f4; margin: 0; padding: 0; }" +
                ".container { max-width: 600px; margin: 20px auto; background: white; padding: 30px; border-radius: 10px; box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1); }" +
                "h2 { text-align: center; color: #333; }" +
                "p { color: #555; line-height: 1.6; }" +
                ".password { font-size: 24px; font-weight: bold; color: #007bff; text-align: center; margin: 20px 0; padding: 10px; border: 1px solid #007bff; border-radius: 5px; background-color: #e7f3ff; }" +
                ".footer { margin-top: 20px; text-align: center; color: #555; font-size: 12px; }" +
                "</style>" +
                "</head>" +
                "<body>" +
                "<div class='container'>" +
                "<h2>Chào mừng bạn mở tài khoản tại web bán áo phông Panda Shirt!</h2>" +
                "<p>Mật khẩu của bạn đã được tạo thành công. Vui lòng ghi nhớ nó!</p>" +
                "<div class='password'>" + plainPassword + "</div>" +
                "<p>Bạn có thể đăng nhập Panda Shirt bằng email đã xác nhận và mật khẩu ở trên.</p>" +
                "<div class='footer'>Nếu bạn có bất kỳ câu hỏi nào, hãy liên hệ với bộ phận hỗ trợ của chúng tôi.</div>" +
                "</div>" +
                "</body>" +
                "</html>";
        // Tạo tài khoản và lưu vào cơ sở dữ liệu
        TaiKhoan taiKhoan = new TaiKhoan();
        ChiTietVaiTro chiTietVaiTro = new ChiTietVaiTro();
        // set vai tro

        taiKhoan.setMatKhau(hashedPassword);
        taiKhoan.setTenDangNhap(email);
        entityManager.persist(taiKhoan);
        VaiTro vt = vaiTroRepository.findByTenVaiTro("KHACHHANG")
                .orElseThrow(() -> new IllegalStateException("Thiếu vai trò tài khoản trong cơ sở dữ liệu."));
        chiTietVaiTro.setVaiTro(vt);
        chiTietVaiTro.setTaiKhoan(taiKhoan);
        chiTietVaiTroRepository.save(chiTietVaiTro);
        // lua khach hang vao db
        KhachHang khachHang = new KhachHang();
        khachHang.setTentaikhoan(email);
        khachHang.setTaiKhoan(taiKhoan);
        // ma kh
        String maKhachHang = "KH" + UUID.randomUUID().toString().replace("-", "").substring(0, 6); // 6 ký tự từ UUID
        khachHang.setMakhachhang(maKhachHang);

        khachHang.setSdt(sdt);
        khachHang.setTenkhachhang(tenkhachhang);
        //khachHang.setDiachi(diachi);
        khachHang.setDelete(true);
        khachHang.setTinhtrang(true);
        khachHang.setMatkhau(hashedPassword);
        khachHang.setTrangthai(1);
        khachHang.setGioitinh(null);
        khachHang.setNgaytao(LocalDate.now());
        khachHangRepository.saveAndFlush(khachHang);
        emailService.sendEmail(email, subject, body);
        redirectAttributes.addFlashAttribute("message", "Bạn đã đăng ký thành công!");
        // Redirect sau khi đăng ký thành công
        return "redirect:/panda/login"; // Quay lại trang đăng nhập sau khi đăng ký
    }
}

