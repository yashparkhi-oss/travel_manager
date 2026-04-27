package project.controller;
import project.service.AiRecommendationService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import java.security.Principal;
import java.util.List;

import project.entity.User;
import project.entity.Trip;
import project.entity.Expense;
import project.repository.UserRepo;
import project.repository.TripRepo;
import project.repository.ExpenseRepo;
import project.service.UserService;
import project.service.MfaService;

@Controller
public class MainController {

    @Autowired private UserService userService;
    @Autowired private UserRepo userRepo;
    @Autowired private TripRepo tripRepo; 
    @Autowired private ExpenseRepo expenseRepo;
    @Autowired private BCryptPasswordEncoder encoder;
    @Autowired private MfaService mfaService;
@Autowired private AiRecommendationService aiRecommendationService;

    // --- AUTHENTICATION & REGISTRATION ---

    @GetMapping("/login") 
    public String login() { 
        return "login"; 
    }

    /**
     * FIX: Added GetMapping to show the registration page.
     * Prevents 405 error when clicking "Sign Up" link.
     */
    @GetMapping("/register")
    public String showRegisterPage() {
        return "register"; 
    }

    @PostMapping("/register")
    public String processRegister(@RequestParam("username") String username, 
                                  @RequestParam("password") String password) {
        User user = new User();
        user.setUsername(username); 
        user.setPassword(encoder.encode(password));
        
        // Admin logic: First user is admin, others are standard users
        long userCount = userRepo.count();
        user.setRole(userCount == 0 ? "ROLE_ADMIN" : "ROLE_USER");
        user.setApproved(userCount == 0); // Admins are auto-approved
        
        userRepo.save(user);
        return "redirect:/login?registered=true";
    }

    // --- DASHBOARD & ROUTING ---

    @GetMapping("/dashboard-router")
    public String dashboardRouter(Authentication auth, HttpServletRequest request) throws ServletException {
        if (auth == null || !auth.isAuthenticated()) return "redirect:/login";
        
        User user = userService.findByUsername(auth.getName());
        if (user == null || !user.isApproved()) { 
            request.logout(); 
            return "redirect:/login?error=pending"; 
        }
        
        // Redirect Admin to Admin Panel, Users to MFA/Dashboard
        if (user.getRole().contains("ADMIN")) {
            return "redirect:/admin/dashboard";
        }
        
        mfaService.sendOtp(user); 
        return "redirect:/verify-otp";
    }

    @GetMapping("/dashboard")
    public String userDashboard(Authentication auth, Model model) {
        if (auth == null) return "redirect:/login";
        User user = userRepo.findByUsername(auth.getName());
        List<Trip> userTrips = tripRepo.findByUser(user);

        model.addAttribute("username", auth.getName());
        model.addAttribute("aiGreeting", "Ready for your next adventure?");
        model.addAttribute("trips", userTrips); 
        model.addAttribute("globalLabels", List.of("Transport", "Food", "Stay"));
        model.addAttribute("globalData", List.of(30, 20, 50));
        return "dashboard"; 
    }

    // --- MFA (OTP) ---

    @GetMapping("/verify-otp") 
    public String showVerifyPage() { 
        return "verify-otp"; 
    }

    @PostMapping("/verify-otp")
    public String processOtp(@RequestParam String otp, Principal principal) {
        User user = userRepo.findByUsername(principal.getName());
        if (user != null && otp.equals(user.getOtp())) {
            user.setOtp(null);
            userRepo.save(user);
            return "redirect:/dashboard";
        }
        return "redirect:/verify-otp?error";
    }

    // --- TRIP MANAGEMENT ---

    @PostMapping("/add-trip")
    public String createTrip(@RequestParam String name,
                             @RequestParam String location, 
                             @RequestParam Double budget, 
                             Principal principal) {
        User user = userRepo.findByUsername(principal.getName());
        Trip trip = new Trip(name, budget, location, user);
        tripRepo.save(trip);
        return "redirect:/dashboard";
    }

    @GetMapping("/trip")
    public String viewTrip(@RequestParam Long id, Model model) {
        Trip trip = tripRepo.findById(id).orElse(null);
        if (trip == null) return "redirect:/dashboard";

        double totalSpent = trip.getTotalSpent();
        double remaining = trip.getBudget() - totalSpent;

String aiAdvice = aiRecommendationService.getAiAdvice(
        trip.getLocation(), 
        trip.getBudget(), 
        totalSpent, 
        "General Travel"
    );

    model.addAttribute("trip", trip);
    model.addAttribute("total", totalSpent);
    model.addAttribute("remaining", remaining);
    model.addAttribute("aiAdvice", aiAdvice); // This now contains the Groq response
    
    return "trip";
        
    }

    // --- EXPENSE MANAGEMENT ---

    @PostMapping("/addExpense")
    public String addExpense(@RequestParam Long tripId,
                             @RequestParam String category,
                             @RequestParam Double amount,
                             @RequestParam String description) {
        Trip trip = tripRepo.findById(tripId).orElse(null);
        if (trip != null) {
            Expense expense = new Expense();
            expense.setCategory(category);
            expense.setAmount(amount);
            expense.setDescription(description);
            expense.setTrip(trip);
            expenseRepo.save(expense);
        }
        return "redirect:/trip?id=" + tripId;
    }

    @PostMapping("/updateExpense")
    public String updateExpense(@RequestParam Long id,
                                @RequestParam Long tripId,
                                @RequestParam String category,
                                @RequestParam Double amount,
                                @RequestParam String description) {
        Expense expense = expenseRepo.findById(id).orElse(null);
        if (expense != null) {
            expense.setCategory(category);
            expense.setAmount(amount);
            expense.setDescription(description);
            expenseRepo.save(expense);
        }
        return "redirect:/trip?id=" + tripId;
    }

    @PostMapping("/deleteExpense")
    public String deleteExpense(@RequestParam Long id, @RequestParam Long tripId) {
        expenseRepo.deleteById(id);
        return "redirect:/trip?id=" + tripId;
    }
}