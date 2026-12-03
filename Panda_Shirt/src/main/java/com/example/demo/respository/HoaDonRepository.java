

package com.example.demo.respository;

import com.example.demo.entity.DonHang;
import com.example.demo.entity.HoaDon;

import com.example.demo.entity.KhachHang;
import com.example.demo.entity.Voucher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;


@Repository

public interface HoaDonRepository extends JpaRepository<HoaDon, Integer> {

    @Query("SELECT hd FROM HoaDon hd LEFT JOIN hd.nhanVien nv LEFT JOIN hd.khachHang kh WHERE " +
            "(hd.khachHang IS NOT NULL OR hd.nhanVien IS NOT NULL OR hd.trangthai <> 0) AND " +
            "(?1 IS NULL OR hd.mahoadon LIKE %?1%) AND " +
            "(?2 IS NULL OR ?2 = '' OR nv.tennhanvien LIKE %?2%) AND " +
            "(?3 IS NULL OR ?3 = '' OR kh.tenkhachhang LIKE %?3%) AND " +
            "(?4 IS NULL OR hd.trangthai = ?4) ORDER BY hd.ngaytao DESC")
    Page<HoaDon> findByMaAndTenAndTrangthaiHD(String mahd,String nv, String tenkh, Integer trangThai, Pageable pageable);

    @Modifying
    @Query("UPDATE HoaDon h SET h.lanin = COALESCE(h.lanin, 0) + 1 " +
            "WHERE h.id = :id AND (:staff = false OR COALESCE(h.lanin, 0) < 4)")
    int recordPrint(@Param("id") int id, @Param("staff") boolean staff);

    @Query("SELECT HD FROM HoaDon HD WHERE HD.id =:id ")
    HoaDon finid(Integer id);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from HoaDon h where h.id = ?1 and h.khachHang is null and h.nhanVien is null and h.trangthai = 0")
    java.util.Optional<HoaDon> lockDraft(int id);


    @Query("SELECT h FROM HoaDon h WHERE h.khachHang IS NULL AND h.nhanVien IS NULL AND h.trangthai = 0")
    List<HoaDon> findHoaDonsWithNullId();



    // Doanh thu theo ngày
    @Query("SELECT COALESCE(SUM(hd.tongtien), 0) " +
            "FROM HoaDon hd " +
            "WHERE hd.trangthai = 1 AND hd.ngaymua = :date")

    BigDecimal getRevenueByDate(@Param("date") LocalDate date);

    // Doanh thu theo từng ngày trong khoảng thời gian
    @Query("SELECT hd.ngaymua, COALESCE(SUM(hd.thanhtien), 0) " +
            "FROM HoaDon hd " +
            "WHERE hd.trangthai = 1 AND hd.ngaymua BETWEEN :startDate AND :endDate " +
            "GROUP BY hd.ngaymua " +
            "ORDER BY hd.ngaymua")
    List<Object[]> getDailyRevenue(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    // Doanh thu theo tháng
    @Query("SELECT COALESCE(SUM(hd.thanhtien), 0) " +
            "FROM HoaDon hd " +
            "WHERE hd.trangthai = 1 AND YEAR(hd.ngaymua) = :year AND MONTH(hd.ngaymua) = :month")
    BigDecimal getRevenueByMonth(@Param("year") int year, @Param("month") int month);

    // Doanh thu theo năm
    @Query("SELECT MONTH(hd.ngaymua), COALESCE(SUM(hd.thanhtien), 0) " +
            "FROM HoaDon hd " +
            "WHERE hd.trangthai = 1 AND YEAR(hd.ngaymua) = :year " +
            "GROUP BY MONTH(hd.ngaymua) " +
            "ORDER BY MONTH(hd.ngaymua)")
    List<Object[]> getMonthlyRevenueByYear(@Param("year") int year);


    @Query ("SELECT hd FROM HoaDon hd WHERE hd.nhanVien IS NULL")
    Page<HoaDon> hienthihd(Pageable pageable);

    @Query("SELECT h FROM HoaDon h WHERE h.khachHang IS NULL AND h.nhanVien IS NULL AND h.trangthai = 0 ORDER BY h.id DESC")
    List<HoaDon> findHoaDonsDesc();

    @Query("SELECT CASE WHEN COUNT(hd) > 0 THEN TRUE ELSE FALSE END " +
            "FROM HoaDon hd WHERE hd.voucher.id = :voucher " +
            "AND hd.khachHang.id = :khachHang ")
    boolean checkmavoucher( int voucher,
                            int khachHang);


//@Query("SELECT CASE WHEN COUNT(hd) > 0 THEN TRUE ELSE FALSE END " +
//            "FROM HoaDon hd WHERE hd.voucher = :voucher " +
//            "AND hd.khachHang = :khachHang " +
//            "AND hd.voucher.loai = true")
//    boolean checkmavoucher(@Param("voucher") Voucher voucher,
//                                        @Param("khachHang") KhachHang khachHang);





//    @Query("SELECT hd FROM HoaDon hd LEFT JOIN hd.nhanVien nv LEFT JOIN hd.khachHang kh WHERE " +
//            "(?1 IS NULL OR hd.mahoadon LIKE %?1%) AND " +
//            "(?2 IS NULL OR nv.tennhanvien LIKE %?2%) AND " +
//            "(?3 IS NULL OR kh.tenkhachhang LIKE %?3%) AND " +
//            "(?4 IS NULL OR hd.trangthai = ?4)"+
//            "ORDER BY hd.ngaytao DESC")
//    Page<HoaDon> findByMaAndTenAndTrangthaiHD(String mahd, String tennv, String tenkh, Integer trangThai, Pageable pageable);
//




}

