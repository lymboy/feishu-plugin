package com.example.feishuproject.team;

import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("team-lab")
class LabPageController {
    @GetMapping(value = "/lab", produces = "text/html;charset=UTF-8")
    ClassPathResource page() {
        return new ClassPathResource("team-lab/index.html");
    }

    @GetMapping(value = "/lab/team-board.js", produces = "application/javascript;charset=UTF-8")
    ClassPathResource board() {
        return new ClassPathResource("team-lab/team-board.js");
    }
}
