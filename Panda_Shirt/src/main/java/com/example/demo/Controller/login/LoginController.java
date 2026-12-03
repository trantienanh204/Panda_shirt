package com.example.demo.Controller.login;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {
    @GetMapping("/")
    public String root(HttpServletRequest request) {
        if (request.getParameter("vnp_TxnRef") != null && request.getParameter("vnp_SecureHash") != null) {
            return "forward:/api/vnpay-payment";
        }
        return "redirect:/panda/trangchu";
    }

    @GetMapping("/panda/login")
    public String showLoginPage() {
        return "Login";
    }

    @GetMapping("/panda/error")
    public String loi() {
        return "error";
    }
}
