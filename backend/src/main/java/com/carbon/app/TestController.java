package com.carbon.app;

// src/main/java/com/carbon/app/TestController.java

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/test")
@CrossOrigin
public class TestController {

    @GetMapping("/hello")
    public String hello() {
        return "Hello Carbon App!";
    }

    @GetMapping("/db")
    public String testDB() {
        return "Database connected!";
    }
}
