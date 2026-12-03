package com.example.demo.Controller.login;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class LoginController {
    @GetMapping("/")
    public String root() {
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
