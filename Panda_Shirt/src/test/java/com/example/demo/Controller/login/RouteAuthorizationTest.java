package com.example.demo.Controller.login;

import com.example.demo.service.TaiKhoanService;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;

@WebMvcTest(LoginController.class)
@Import(SecurityConfig.class)
class RouteAuthorizationTest {
    @Autowired FilterChainProxy filters;
    @MockBean TaiKhoanService accounts;

    @ParameterizedTest
    @CsvSource({
            "GET, /panda/trangchu,              GUEST,    204",
            "GET, /panda/sanphamchitiet/1,      GUEST,    204",
            "GET, /api/vnpay-payment,           GUEST,    204",
            "GET, /api/vnpay-ipn,               GUEST,    204",
            "GET, /panda/giohang,               GUEST,    302",
            "GET, /panda/giohang,               KHACHHANG,204",
            "GET, /diachi/themdiachi,           NHANVIEN, 403",
            "GET, /panda/banhangoffline/hienthi,GUEST,    302",
            "GET, /panda/banhangoffline/hienthi,KHACHHANG,403",
            "GET, /panda/banhangoffline/hienthi,NHANVIEN, 204",
            "GET, /panda/nhanvien/duyetdon,     QUANLY,   204",
            "GET, /panda/thongke,               NHANVIEN, 403",
            "GET, /panda/thongke,               QUANLY,   204",
            "GET, /panda/tknhanvien,            KHACHHANG,403",
            "GET, /panda/doimatkhau,            NHANVIEN, 204",
            "GET, /panda/doimatkhau,            KHACHHANG,204",
            "POST, /api/submitOrder,            KHACHHANG,403",
            "POST, /panda/hoadon/xuatfile,      QUANLY,   403",
            "GET, /panda/giohang/test,          KHACHHANG,403",
            "GET, /unexpected-route,            KHACHHANG,403"
    })
    void enforcesRouteRole(String method, String path, String role, int expectedStatus) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        if (!role.equals("GUEST")) {
            var user = UsernamePasswordAuthenticationToken.authenticated("account", null,
                    AuthorityUtils.createAuthorityList("ROLE_" + role));
            request.getSession().setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                    new SecurityContextImpl(user));
        }
        var response = new MockHttpServletResponse();
        filters.doFilter(request, response, (req, res) -> ((HttpServletResponse) res).setStatus(204));
        assertEquals(expectedStatus, response.getStatus());
    }
}
