package com.example.demo.services;

import com.example.demo.Controller.admin.ThongKeController;
import com.example.demo.entity.*;
import com.example.demo.respository.HoaDonRepository;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReportingTest {
    @Test
    void monthlyRevenueUsesOnlyPurchasesInCurrentYear() {
        var repository = mock(HoaDonRepository.class);
        var service = new ThongKeService();
        ReflectionTestUtils.setField(service, "hoaDonRepository", repository);
        var today = LocalDate.now().withDayOfMonth(1);
        when(repository.findAll()).thenReturn(List.of(purchase(today), purchase(today.minusYears(1)), purchase(null)));
        assertEquals(BigDecimal.TEN, service.calculateMonthlyRevenue().get(today.getMonthValue()));
    }

    @Test
    void dailyReportsIncludeOnlineAndWalkInSalesAndSkipUndatedAndCancelledPurchases() {
        var repository = mock(HoaDonRepository.class);
        var service = new ThongKeService();
        ReflectionTestUtils.setField(service, "hoaDonRepository", repository);
        var today = LocalDate.now();
        var online = purchase(today);
        online.setNhanVien(null);
        var walkIn = purchase(today);
        walkIn.setKhachHang(null);
        var cancelled = purchase(today);
        cancelled.setTrangthai(0);
        when(repository.findAll()).thenReturn(List.of(online, walkIn, cancelled, purchase(null)));

        var daily = service.getDailyRevenue(today.minusDays(1), today);
        assertEquals(BigDecimal.ZERO, daily.get(0).get("revenue"));
        assertEquals(BigDecimal.valueOf(20), daily.get(1).get("revenue"));
        assertEquals(today.toString(), daily.get(1).get("date"));
        assertEquals(BigDecimal.valueOf(20), service.calculateMonthlyRevenue().get(today.getMonthValue()));
        assertEquals(BigDecimal.valueOf(30), service.calculateTotalRevenue());
        assertEquals(3, service.countSuccessfulProducts());
    }

    private HoaDon purchase(LocalDate date) {
        var invoice = new HoaDon();
        invoice.setTrangthai(1);
        invoice.setNgaymua(date);
        invoice.setKhachHang(new KhachHang());
        invoice.setNhanVien(new NhanVien());
        invoice.setThanhtien(BigDecimal.TEN);
        return invoice;
    }

    @Test
    void excelDownloadContainsTheReportedRevenue() throws Exception {
        var controller = new ThongKeController();
        var stats = mock(ThongKeService.class);
        when(stats.calculateTotalRevenue()).thenReturn(BigDecimal.TEN);
        ReflectionTestUtils.setField(controller, "thongKeService", stats);
        ReflectionTestUtils.setField(controller, "exportExcelService", new ExportExcelService());
        var result = controller.exportDataToExcel();
        assertEquals(200, result.getStatusCode().value());
        var data = assertInstanceOf(byte[].class, result.getBody());
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(data))) {
            assertEquals(3, workbook.getNumberOfSheets());
            assertEquals(10, workbook.getSheetAt(0).getRow(0).getCell(1).getNumericCellValue());
        }
    }
}
