package com.daengdong.daengdong.config;

import com.daengdong.daengdong.entity.User;
import com.daengdong.daengdong.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SampleDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:false}")
    private boolean enabled;

    @Override
    public void run(String... args) {
        if (!enabled || userRepository.existsByUsername("demo123")) {
            return;
        }
        userRepository.save(User.builder()
                .username("demo123")
                .password(passwordEncoder.encode("password123"))
                .nickname("데모유저")
                .email("demo@daengdong.local")
                .emailVerified(true)
                .build());
    }
}
