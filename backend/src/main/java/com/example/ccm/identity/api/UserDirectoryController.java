package com.example.ccm.identity.api;

import com.example.ccm.identity.application.UserDirectory;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/user-directory")
public class UserDirectoryController {
    private final UserDirectory directory;

    public UserDirectoryController(UserDirectory directory) { this.directory = directory; }

    @GetMapping
    List<UserDirectory.Entry> list() { return directory.listActive(); }
}
