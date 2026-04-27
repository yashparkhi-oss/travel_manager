package project.controller;

import project.service.UserService;
import java.lang.management.ManagementFactory;
import java.security.Principal;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.sun.management.OperatingSystemMXBean;

import project.entity.Expense;
import project.entity.User;
import project.repository.ExpenseRepo;
import project.repository.TripRepo;
import project.repository.UserRepo;

@Controller
@RequestMapping("/admin")
public class AdminController {

    @Autowired private UserRepo userRepo;
    @Autowired private UserService userService;
    @Autowired private TripRepo tripRepo;
    @Autowired private ExpenseRepo expenseRepo;

    @GetMapping("/dashboard")
    public String adminDashboard(@RequestParam(value = "search", required = false) String search, 
                                Model model, Principal principal) {
        
        String adminName = (principal != null) ? principal.getName() : "Debug_Admin";
        model.addAttribute("currentAdmin", adminName);

        // --- 1. SYSTEM METRICS (CPU & RAM) ---
        try {
            OperatingSystemMXBean osBean = ManagementFactory.getPlatformMXBean(OperatingSystemMXBean.class);
            double cpuLoad = osBean.getCpuLoad() * 100;
            long totalMem = osBean.getTotalMemorySize() / (1024 * 1024);
            long freeMem = osBean.getFreeMemorySize() / (1024 * 1024);
            
            model.addAttribute("cpuUsage", String.format("%.1f", cpuLoad));
            model.addAttribute("memUsage", totalMem - freeMem);
            model.addAttribute("memTotal", totalMem);
        } catch (Exception e) {
            model.addAttribute("cpuUsage", "0");
            model.addAttribute("memUsage", "0");
            model.addAttribute("memTotal", "1024");
        }

        // --- 2. BUSINESS LOGIC STATS ---
        List<User> allUsers = userRepo.findAll();
        long pendingCount = allUsers.stream().filter(u -> !u.isApproved()).count();
        double totalExpenses = expenseRepo.findAll().stream().mapToDouble(Expense::getAmount).sum();

        model.addAttribute("totalUsers", allUsers.size());
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("globalTotal", String.format("%.1f", totalExpenses / 1000)); // Shown in 'k'

        // --- 3. USER LIST WITH SEARCH ---
        List<User> filteredUsers = allUsers;
        if (search != null && !search.trim().isEmpty()) {
            filteredUsers = allUsers.stream()
                    .filter(u -> u.getUsername().toLowerCase().contains(search.toLowerCase()))
                    .collect(Collectors.toList());
        }
        model.addAttribute("users", filteredUsers);

        return "admin-dashboard";
    }

    @PostMapping("/approve/{id}")
    public String approveUser(@PathVariable Long id) {
        User user = userRepo.findById(id).orElse(null);
        if (user != null) {
            user.setApproved(true);
            userRepo.save(user);
        }
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/delete/{id}")
    public String deleteUser(@PathVariable Long id, Principal principal) {
        User userToDelete = userRepo.findById(id).orElse(null);
        if (userToDelete != null && (principal == null || !userToDelete.getUsername().equals(principal.getName()))) {
            userRepo.deleteById(id);
        }
        return "redirect:/admin/dashboard";
    }
}