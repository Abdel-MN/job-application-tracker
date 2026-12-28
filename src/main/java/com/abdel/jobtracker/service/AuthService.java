package com.abdel.jobtracker.service;

import com.abdel.jobtracker.dto.AuthRequest;
import com.abdel.jobtracker.dto.AuthResponse;
import com.abdel.jobtracker.entity.User;
import com.abdel.jobtracker.exception.EmailAlreadyRegisteredException;
import com.abdel.jobtracker.repository.UserRepository;
import com.abdel.jobtracker.security.JwtService;
import java.util.Locale;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public AuthResponse register(AuthRequest request) {
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException();
        }
        User user = userRepository.save(new User(email, passwordEncoder.encode(request.password()), request.name()));
        return issueToken(user);
    }

    public AuthResponse login(AuthRequest request) {
        String email = normalize(request.email());
        authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
        return issueToken(userRepository.findByEmail(email).orElseThrow());
    }

    private AuthResponse issueToken(User user) {
        return AuthResponse.bearer(jwtService.generateToken(user.getId()), jwtService.getExpiration().toSeconds());
    }

    private static String normalize(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
