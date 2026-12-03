package com.example.demo.service;

import com.example.demo.entity.TaiKhoan;
import com.example.demo.respository.TaiKhoanRepo;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.mindrot.jbcrypt.BCrypt;
import java.nio.charset.StandardCharsets;

import java.security.SecureRandom;
import java.util.Locale;

@Service
public class QuenmatkhauService {
    private static final SecureRandom RANDOM = new SecureRandom();
    @Autowired
    TaiKhoanRepo taiKhoanRepo;

    private final JavaMailSender mailSender;

    public QuenmatkhauService(JavaMailSender javaMailSender) {
        this.mailSender = javaMailSender;
    }

    private void guimail(String toEmail, String subject, String body) throws MessagingException {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "utf-8");
        helper.setTo(toEmail);
        helper.setSubject(subject);
        helper.setText(body, true);
        mailSender.send(mimeMessage);

    }

    public String random() {
        return String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
    }

    public TaiKhoan timkiemnhanvien(String taikhoan) {
        return taiKhoanRepo.findByTenDangNhap(taikhoan);

    }


    public boolean sendEmail(String toEmail, String otp) {
        String subject = "Mã xác nhận đặt lại mật khẩu Panda Shirt";
        String body = "<!DOCTYPE html>\n" +
                "<html lang=\"vi\">\n" +
                "<head>\n" +
                "    <meta charset=\"UTF-8\">\n" +
                "    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n" +
                "    <title>Thông báo mã CAPTCHA</title>\n" +
                "    <style>\n" +
                "        body {\n" +
                "            font-family: Arial, sans-serif;\n" +
                "            background-color: #f4f4f4;\n" +
                "            margin: 0;\n" +
                "            padding: 0;\n" +
                "        }\n" +
                "        .email-container {\n" +
                "            background-color: #ffffff;\n" +
                "            max-width: 600px;\n" +
                "            margin: 0 auto;\n" +
                "            padding: 20px;\n" +
                "            border-radius: 8px;\n" +
                "            box-shadow: 0 2px 10px rgba(0, 0, 0, 0.1);\n" +
                "        }\n" +
                "        .header {\n" +
                "            text-align: center;\n" +
                "            background-color: #FF8C00;\n" +
                "            color: white;\n" +
                "            padding: 10px;\n" +
                "            border-radius: 8px 8px 0 0;\n" +
                "        }\n" +
                "        .header h1 {\n" +
                "            margin: 0;\n" +
                "            font-size: 24px;\n" +
                "        }\n" +
                "        .content {\n" +
                "            padding: 20px;\n" +
                "            text-align: center;\n" +
                "        }\n" +
                "        .content h2 {\n" +
                "            color: #333;\n" +
                "            margin-bottom: 20px;\n" +
                "        }\n" +
                "        .captcha-code {\n" +
                "            display: inline-block;\n" +
                "            background-color: #f7f7f7;\n" +
                "            font-size: 24px;\n" +
                "            letter-spacing: 2px;\n" +
                "            color: #007bff;\n" +
                "            padding: 10px 20px;\n" +
                "            border: 2px dashed #007bff;\n" +
                "            border-radius: 8px;\n" +
                "            margin-bottom: 20px;\n" +
                "        }\n" +
                "        .content p {\n" +
                "            color: #555;\n" +
                "            margin-bottom: 20px;\n" +
                "        }\n" +
                "        .footer {\n" +
                "            text-align: center;\n" +
                "            font-size: 12px;\n" +
                "            color: #aaa;\n" +
                "            margin-top: 20px;\n" +
                "        }\n" +
                "    </style>\n" +
                "</head>\n" +
                "<body>\n" +
                "\n" +
                "<div class=\"email-container\">\n" +
                "    <div class=\"header\">\n" +
                "        <h1>Xác nhận OTP</h1>\n" +
                "    </div>\n" +
                "    <div class=\"content\">\n" +
                "        <h2>Đây là mã OTP của bạn</h2>\n" +
                "        <div class=\"captcha-code\">\n" +
                otp +
                "        </div>\n" +
                "        <p>Vui lòng nhập mã OTP này để xác nhận.</p>\n" +
                "    </div>\n" +
                "    <div class=\"footer\">\n" +
                "        <p>Nếu bạn không yêu cầu mã này, vui lòng bỏ qua email này.</p>\n" +
                "    </div>\n" +
                "</div>\n" +
                "\n" +
                "</body>\n" +
                "</html>\n";

        try {
            guimail(toEmail, subject, body);
            return true;
        } catch (MessagingException | MailException e) {
            return false;
        }
    }

    public static boolean validNewPassword(String password) {
        return password != null && !password.isBlank() && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public void updatePassword(TaiKhoan account, String newPassword) {
        String hashed = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        account.setMatKhau(hashed);
        if (account.getNhanVien() != null) {
            account.getNhanVien().setMatkhau(hashed);
        }
        if (account.getKhachHang() != null) {
            account.getKhachHang().setMatkhau(hashed);
        }
        taiKhoanRepo.save(account);
    }
}

