package project.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import project.entity.User;
import project.repository.UserRepo;
import java.time.LocalDateTime;
import java.util.Random;

@Service
public class MfaService {
    @Autowired private JavaMailSender mailSender;
    @Autowired private UserRepo userRepo;

    public void sendOtp(User user) {
        // Generate 6-digit OTP
        String otp = String.valueOf(new Random().nextInt(899999) + 100000);
        user.setOtp(otp);
        user.setOtpExpiry(LocalDateTime.now().plusMinutes(5));
        userRepo.save(user);

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(user.getUsername()); // Ensure username is a valid email!
            message.setSubject("TravelManager Security Code");
            message.setText("Your security code is: " + otp + ". It expires in 5 minutes.");
            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("Failed to send email: " + e.getMessage());
            // In a real app, you'd handle this more gracefully
        }
    }
}