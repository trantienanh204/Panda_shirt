package com.example.demo.Controller.login;

import com.example.demo.DTO.TaiKhoanDTO;
import com.example.demo.service.TaiKhoanService;
import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.util.Set;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http.cors(withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/", "/Image/**", "/image/**", "/CSS/**", "/Javascrip/**", "/favicon.ico",
                                "/panda/error", "/panda/login", "/panda/register", "/panda/verify", "/panda/verifyOtp")
                                .permitAll()
                        .requestMatchers(HttpMethod.GET, "/panda/trangchu", "/panda/search", "/panda/sanphamchitiet/{id}",
                                "/panda/sanpham/hinh-anh/{id}", "/panda/giohang/findSanPhamChiTietId",
                                "/panda/checkLoginStatus", "/panda/voucher/active-public", "/quenmatkhau/timtaikhoan",
                                "/api/provinces", "/api/districts", "/api/wards", "/api/vnpay-payment", "/api/vnpay-ipn",
                                "/home/index", "/home/about").permitAll()
                        .requestMatchers(HttpMethod.POST, "/quenmatkhau/guimail", "/quenmatkhau/xacnhan",
                                "/quenmatkhau/doimatkhau", "/quenmatkhau/guiLaiMa").permitAll()
                        .requestMatchers("/panda/giohang/test").denyAll()
                        .requestMatchers("/panda/doimatkhau").authenticated()
                        .requestMatchers("/panda/giohang/**", "/panda/thanhtoan", "/panda/taikhoan",
                                "/panda/donhangchitiet/**", "/diachi/**", "/api/submitOrder")
                                .hasRole("KHACHHANG")
                        .requestMatchers("/panda/banhangoffline/**", "/panda/nhanvien/**", "/panda/image/{id}")
                                .hasAnyRole("NHANVIEN", "QUANLY")
                        .requestMatchers("/panda/**", "/api/sendemails").hasRole("QUANLY")
                        .anyRequest().denyAll())
                .formLogin(form -> form.loginPage("/panda/login")
                        .failureUrl("/panda/login?error=true")
                        .successHandler(customAuthenticationSuccessHandler()))
                .logout(logout -> logout.logoutUrl("/panda/logout")
                        .logoutSuccessUrl("/panda/login").permitAll())
                .build();
    }

    @Bean
    public AuthenticationSuccessHandler customAuthenticationSuccessHandler() {
        return (request, response, authentication) -> {
            Set<String> roles = AuthorityUtils.authorityListToSet(authentication.getAuthorities());
            String path = "/panda/trangchu";
            if (roles.contains("ROLE_QUANLY")) {
                path = "/panda/vaitro";
            } else if (roles.contains("ROLE_NHANVIEN")) {
                path = "/panda/banhangoffline/hienthi";
            }
            response.sendRedirect(request.getContextPath() + path);
        };
    }

    @Bean
    public UserDetailsService userDetailsService(TaiKhoanService taiKhoanService) {
        return tenDangNhap -> {
            TaiKhoanDTO account = taiKhoanService.findByTenDangNhap(tenDangNhap);
            if (account == null) {
                throw new UsernameNotFoundException("Tài khoản không tồn tại");
            }
            boolean activeStaff = account.getNhanVienDTO() != null && Boolean.TRUE.equals(account.getNhanVienDTO().getTinhtrang());
            boolean activeCustomer = account.getKhachHangDTO() != null && Boolean.TRUE.equals(account.getKhachHangDTO().getDelete());
            if (!activeStaff && !activeCustomer) {
                throw new DisabledException("Tài khoản đã bị vô hiệu hóa");
            }
            String[] roles = account.getChiTietVaiTros().stream()
                    .map(role -> role.getVaiTroDTO().getTenVaiTro())
                    .toArray(String[]::new);
            return User.withUsername(account.getTenDangNhap()).password(account.getMatKhau()).roles(roles).build();
        };
    }

    @Bean
    public AuthenticationProvider authenticationProvider(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
