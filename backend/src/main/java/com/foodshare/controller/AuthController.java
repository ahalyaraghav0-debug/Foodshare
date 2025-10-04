package com.foodshare.controller;

import com.foodshare.dto.UserDto;
import com.foodshare.model.User;
import com.foodshare.repository.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;

import java.time.Instant;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody UserDto dto, HttpSession session) {
        if (userRepository.findByUsername(dto.getUsername()).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("username","already exists"));
        }
    User u = new User();
    u.setUsername(dto.getUsername());
    u.setPassword(passwordEncoder.encode(dto.getPassword()));
        u.setRole(dto.getRole());
        u.setContact(dto.getContact());
        u.setCreatedAt(Instant.now());
        User saved = userRepository.save(u);
        dto.setId(saved.getId());
        dto.setPassword(null);
        // set session attributes so the user is logged in immediately after registration
        session.setAttribute("username", saved.getUsername());
        session.setAttribute("role", saved.getRole());
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody UserDto dto, HttpSession session) {
        return userRepository.findByUsername(dto.getUsername())
                .map(u -> {
                    if (passwordEncoder.matches(dto.getPassword(), u.getPassword())) {
                        // store minimal info in session
                        session.setAttribute("username", u.getUsername());
                        session.setAttribute("role", u.getRole());
                        return ResponseEntity.ok(Map.of("username", u.getUsername(), "role", u.getRole()));
                    }
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","invalid credentials"));
                }).orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","invalid credentials")));
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(HttpSession session) {
        Object username = session.getAttribute("username");
        Object role = session.getAttribute("role");
        if (username == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","not authenticated"));
        return ResponseEntity.ok(Map.of("username", username, "role", role));
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("status","ok"));
    }

    // change password for authenticated user
    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody Map<String, String> body, HttpSession session) {
        Object usernameObj = session.getAttribute("username");
        if (usernameObj == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","not authenticated"));
        String username = usernameObj.toString();
        String oldPass = body.getOrDefault("oldPassword", "");
        String newPass = body.getOrDefault("newPassword", "");
        if (newPass.isBlank()) return ResponseEntity.badRequest().body(Map.of("newPassword","must not be blank"));
        return userRepository.findByUsername(username).map(u -> {
            if (!passwordEncoder.matches(oldPass, u.getPassword())) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error","invalid credentials"));
            }
            u.setPassword(passwordEncoder.encode(newPass));
            userRepository.save(u);
            return ResponseEntity.ok(Map.of("status","password changed"));
        }).orElseGet(() -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error","user not found")));
    }

    // list users (admin only)
    @GetMapping("/users")
    public ResponseEntity<?> listUsers(HttpSession session) {
        Object role = session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role.toString())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error","forbidden"));
        }
        var users = userRepository.findAll().stream().map(u -> Map.of(
                "id", u.getId(),
                "username", u.getUsername(),
                "role", u.getRole(),
                "contact", u.getContact()
        )).toList();
        return ResponseEntity.ok(users);
    }

    // promote user to a role (admin only)
    @PostMapping("/promote")
    public ResponseEntity<?> promoteUser(@RequestBody Map<String, String> body, HttpSession session) {
        Object role = session.getAttribute("role");
        if (role == null || !"ADMIN".equals(role.toString())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error","forbidden"));
        }
        String username = body.get("username");
        String newRole = body.get("role");
        if (username == null || newRole == null) return ResponseEntity.badRequest().body(Map.of("error","username and role required"));
        return userRepository.findByUsername(username).map(u -> {
            u.setRole(newRole);
            userRepository.save(u);
            return ResponseEntity.ok(Map.of("status","ok","username",u.getUsername(),"role",u.getRole()));
        }).orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error","user not found")));
    }
}
