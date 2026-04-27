package project.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // 1. Disable CSRF for development to avoid 403 errors on POST requests
            .csrf(csrf -> csrf.disable()) 
            
            // 2. Define who can access which URL
            .authorizeHttpRequests(auth -> auth
                // Publicly accessible pages
                .requestMatchers("/login", "/register", "/verify-otp", "/fix-admin", "/css/**", "/js/**").permitAll()
                
                // Restricted to ADMIN role only
                .requestMatchers("/admin/**").hasRole("ADMIN")
                
                // Everything else (like /dashboard) requires being logged in
                .anyRequest().authenticated()
            )
            
            // 3. Configure Login Behavior
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login") // Matches the 'action' in your login.html form
                .defaultSuccessUrl("/dashboard-router", true) // Forces the router logic to run
                .failureUrl("/login?error=true")
                .permitAll()
            )
            
            // 4. Configure Logout Behavior
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            );

        return http.build();
    }

    @Bean
    public BCryptPasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}