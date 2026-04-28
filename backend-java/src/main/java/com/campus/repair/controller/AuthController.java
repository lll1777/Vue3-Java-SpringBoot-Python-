package com.campus.repair.controller;

import com.campus.repair.dto.LoginDTO;
import com.campus.repair.dto.UserDTO;
import com.campus.repair.entity.User;
import com.campus.repair.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    
    @Autowired
    private UserService userService;
    
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginDTO loginDTO) {
        Map<String, Object> result = userService.login(loginDTO);
        return ResponseEntity.ok(result);
    }
    
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody UserDTO userDTO) {
        User user = userService.register(userDTO);
        Map<String, Object> result = new HashMap<>();
        result.put("message", "注册成功");
        result.put("user", userService.convertToDTO(user));
        return ResponseEntity.ok(result);
    }
    
    @GetMapping("/me")
    public ResponseEntity<UserDTO> getCurrentUser() {
        User user = userService.getCurrentUser();
        return ResponseEntity.ok(userService.convertToDTO(user));
    }
}
