package com.example.demo.services;

import com.example.demo.Controller.InvoicePrintController;
import com.example.demo.entity.HoaDon;
import com.example.demo.entity.HoaDonCT;
import com.example.demo.entity.KichThuoc;
import com.example.demo.entity.MauSac;
import com.example.demo.entity.SanPham;
import com.example.demo.entity.SanPhamChiTiet;
import com.example.demo.respository.HoaDonCTRepository;
import com.example.demo.respository.HoaDonRepository;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfReader;
import com.itextpdf.kernel.pdf.canvas.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ResponseStatusException;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InvoicePrintTest {
    private final HoaDonRepository invoices = mock(HoaDonRepository.class);
    private final HoaDonCTRepository details = mock(HoaDonCTRepository.class);
    private final SpringTemplateEngine templates = new SpringTemplateEngine();
    private final InvoicePrintController controller = new InvoicePrintController(invoices, details, templates);

    @Test
    void rendersVietnameseAndTheSalePriceForWalkInInvoicesAndUsesTheStaffLimit() throws Exception {
        var resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding("UTF-8");
        templates.setTemplateResolver(resolver);
        var invoice = new HoaDon(42);
        invoice.setMahoadon("HD42");
        invoice.setThanhtien(new BigDecimal("84000"));
        invoice.setTongtien(invoice.getThanhtien());
        var product = new SanPham();
        product.setTensp("Áo trắng");
        var variant = new SanPhamChiTiet();
        variant.setSanPham(product);
        variant.setDongia(999999);
        variant.setKichThuoc(new KichThuoc());
        variant.setMauSac(new MauSac());
        var line = new HoaDonCT();
        line.setSanPhamChiTiet(variant);
        line.setDongia(new BigDecimal("42000"));
        line.setSoluong(2);
        line.setTongtien(invoice.getTongtien());
        when(invoices.findById(42)).thenReturn(Optional.of(invoice));
        when(details.findhoadonct(42)).thenReturn(List.of(line));
        when(invoices.recordPrint(42, false)).thenReturn(1);

        var response = controller.printForAdmin(42);
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        try (var pdf = new PdfDocument(new PdfReader(new ByteArrayInputStream(response.getBody())))) {
            var text = PdfTextExtractor.getTextFromPage(pdf.getFirstPage());
            assertTrue(text.contains("Khách lẻ"));
            assertTrue(text.contains("42.000"));
            assertFalse(text.contains("999.999"));
        }
        verify(invoices).recordPrint(42, false);
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(ResponseStatusException.class, () -> controller.printForStaff(42)).getStatusCode());
        verify(invoices).recordPrint(42, true);
    }

    @Test
    void missingInvoiceDoesNotConsumeAPrint() {
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ResponseStatusException.class, () -> controller.printForStaff(12)).getStatusCode());
        verify(invoices, never()).recordPrint(anyInt(), anyBoolean());
    }
}