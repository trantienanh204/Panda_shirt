package com.example.demo.service;

import com.example.demo.entity.Voucher;
import com.example.demo.respository.VoucherRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.mail.SimpleMailMessage;

import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {
    @Autowired
    JavaMailSender mailSender;
    @org.springframework.beans.factory.annotation.Value("${spring.mail.username}")
    private String sender;
    @Autowired
    VoucherRepository voucherRepository;
    public void guimail(String toEmail, String subject, String body) throws MessagingException {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "utf-8");
        helper.setFrom(sender);
        helper.setTo(toEmail);
        helper.setSubject(subject);
        helper.setText(body, true);
        mailSender.send(mimeMessage);

    }

    public Voucher layvoucher(Integer id){
     return  voucherRepository.findById(id).orElse(null);
    }



        @SneakyThrows
        public void sendEmail(String to, String subject, String body) {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            if (sender != null && !sender.isBlank()) {
                helper.setFrom(sender.trim());
            }
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(body, true); // true để chỉ định nội dung là HTML
            mailSender.send(message);
        }



    public void sendEmailOTP(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        if (sender != null && !sender.isBlank()) {
            message.setFrom(sender.trim());
        }
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }

    }

