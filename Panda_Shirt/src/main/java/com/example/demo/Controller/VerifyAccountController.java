package com.example.demo.Controller;

import com.example.demo.service.EmailVerification;
import static com.example.demo.service.EmailVerification.REGISTRATION;
import com.example.demo.service.EmailService;

import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import org.springframework.mail.MailException;

@Controller
@RequestMapping("/panda")
public class VerifyAccountController {
    @Autowired
    EmailService emailService;
    @GetMapping("/verify")
    public String showVerifyAccount(){
        return "VerifyAccount";
    }
    @PostMapping("/verify")
    public String verifyAccount(HttpSession session, Model model, @RequestParam("email") String email) {
        REGISTRATION.clear(session);
        if (!EmailVerification.validAddress(email)) {
            model.addAttribute("emailFormat", "Vui lòng nhập địa chỉ email hợp lệ.");
            return "VerifyAccount";
        }
        String otp = EmailVerification.newCode();
        String subject = "Chào mừng khách hàng mới !";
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
                "<p>Mã otp xác nhận của bạn là:"+
                "<div class='password'>" + otp + "</div>" +
                "<p>Mã otp xác nhận của bạn có hiệu lực trong vòng 1 phút, vui lòng lưa ý !</a>.</p>" +
                "</div>" +
                "</body>" +
                "</html>";
        // gửi mail
        try {
            emailService.sendEmail(email, subject, body);
        } catch (MailException e) {
            model.addAttribute("error", "Gửi email thất bại. Vui lòng thử lại.");
            return "VerifyAccount";
        }
        REGISTRATION.issued(session, email, otp);
        return "redirect:/panda/verifyOtp";
    }
    // show form nhap otp
    @GetMapping("/verifyOtp")
    public String showVerifyOtp(){
        return "VerifyAccountOTP";
    }
    // xử lý otp
    @PostMapping("/verifyOtp")
    public String verifyOtp(@RequestParam("otp") String inputOtp, HttpSession session, RedirectAttributes redirectAttributes) {
        if (REGISTRATION.verify(session, inputOtp)) {
            return "redirect:/panda/register";
        }
        if (REGISTRATION.pendingEmail(session) == null) {
            redirectAttributes.addFlashAttribute("error", "Vui lòng yêu cầu mã OTP mới.");
            return "redirect:/panda/verify";
        }
        redirectAttributes.addFlashAttribute("OtpError", "Mã OTP không chính xác, vui lòng thử lại.");
        return "redirect:/panda/verifyOtp";
    }
}
