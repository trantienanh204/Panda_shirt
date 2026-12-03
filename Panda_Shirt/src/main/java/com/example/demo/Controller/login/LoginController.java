package com.example.demo.Controller.login;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/panda")
public class LoginController {
    @GetMapping("/login")
    public String showLoginPage() {
        return "Login";
    }

    @GetMapping("/error")
    public String loi() {
        return "error";
    }
}
