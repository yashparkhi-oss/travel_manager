package project.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import project.entity.User;
import project.repository.UserRepo;

import java.util.Collections;
import java.util.List;

@Service
public class UserService implements UserDetailsService { // <--- CRITICAL: Must implement this

    @Autowired
    private UserRepo userRepository;

    // --- THIS IS THE METHOD SPRING SECURITY USES TO LOGIN ---
@Override
public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    User user = userRepository.findByUsername(username);
    if (user == null) {
        throw new UsernameNotFoundException("User not found");
    }

    // This ensures the role ALWAYS has the ROLE_ prefix Spring expects
    String roleName = user.getRole();
    if (!roleName.startsWith("ROLE_")) {
        roleName = "ROLE_" + roleName;
    }

    return org.springframework.security.core.userdetails.User.builder()
            .username(user.getUsername())
            .password(user.getPassword())
            .authorities(roleName) 
            .build();
}

    // --- Your existing methods ---
    public User findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public List<User> findAllUsers() {
        return userRepository.findAll();
    }

    public User findById(Long id) {
        return userRepository.findById(id).orElse(null);
    }

    public void save(User user) {
        userRepository.save(user);
    }
}