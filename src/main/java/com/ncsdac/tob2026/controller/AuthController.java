package com.ncsdac.tob2026.controller;

import com.ncsdac.tob2026.dto.AttendanceDtos;
import com.ncsdac.tob2026.model.AppUser;
import com.ncsdac.tob2026.model.enums.AgeLevel;
import com.ncsdac.tob2026.repository.AppUserRepository;
import com.ncsdac.tob2026.security.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final AppUserRepository userRepository;
    private final JwtService jwtService;

    @PostMapping("/login")
    public AttendanceDtos.LoginResponse login(@Valid @RequestBody AttendanceDtos.LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));

        AppUser user = userRepository.findByUsernameIgnoreCase(request.username()).orElseThrow();
        String token = jwtService.generateToken(user);

        return new AttendanceDtos.LoginResponse(
                token,
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getRole(),
                user.getAllowedAgeLevels().stream().map(AgeLevel::getLabel).toList()
        );
    }


}
