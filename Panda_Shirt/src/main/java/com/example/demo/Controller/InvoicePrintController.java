package com.example.demo.Controller;

import com.example.demo.entity.HoaDon;
import com.example.demo.entity.HoaDonCT;
import com.example.demo.respository.HoaDonCTRepository;
import com.example.demo.respository.HoaDonRepository;
import com.itextpdf.html2pdf.HtmlConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequiredArgsConstructor
@Transactional
public class InvoicePrintController {
    private final HoaDonRepository invoices;
    private final HoaDonCTRepository details;
    private final TemplateEngine templateEngine;

    @PostMapping("/panda/hoadon/xuatfile")
    public ResponseEntity<byte[]> printForAdmin(@RequestParam("id") int id) {
        return print(id, false);
    }

    @PostMapping("/panda/nhanvien/xemhoadon/xuatfile")
    public ResponseEntity<byte[]> printForStaff(@RequestParam("id") int id) {
        return print(id, true);
    }

    private ResponseEntity<byte[]> print(int id, boolean staff) {
        HoaDon invoice = invoices.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        List<HoaDonCT> lines = details.findhoadonct(id);
        if (lines.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Hóa đơn chưa có sản phẩm");
        }
        Context context = new Context();
        context.setVariable("invoice", invoice);
        context.setVariable("hoadonct", lines);
        context.setVariable("printedAt", LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy - HH:mm:ss")));

        ByteArrayOutputStream output = new ByteArrayOutputStream();
        HtmlConverter.convertToPdf(templateEngine.process("pdf", context), output);
        if (invoices.recordPrint(id, staff) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Hóa đơn đã đạt giới hạn in");
        }
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=hoadon-" + id + ".pdf")
                .body(output.toByteArray());
    }
}