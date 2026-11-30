package com.example.ccm.identity.application;

import com.example.ccm.identity.infrastructure.AppUserRepository;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements ApplicationRunner {
    private final AppUserRepository users;
    private final UserService userService;
    private final String username;
    private final String password;

    public AdminBootstrap(AppUserRepository users, UserService userService,
                          @Value("${ccm.bootstrap-admin.username:}") String username,
                          @Value("${ccm.bootstrap-admin.password:}") String password) {
        this.users = users;
        this.userService = userService;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (username.isBlank() || password.isBlank() || users.count() > 0) return;
        userService.create(username, password, "Administrator", null, null, Set.of("ADMIN"));
    }
}
