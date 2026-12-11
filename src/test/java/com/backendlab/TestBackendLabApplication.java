package com.backendlab;

import org.springframework.boot.SpringApplication;

public class TestBackendLabApplication {

    public static void main(String[] args) {
        SpringApplication.from(BackendLabApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
