package com.inventorypro;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.ServletComponentScan;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ServletComponentScan
@EnableScheduling
public class InventoryProApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder builder) {
        return builder.sources(InventoryProApplication.class);
    }
    public static void main(String[] args) {
        SpringApplication.run(InventoryProApplication.class, args);
        System.out.println("  InventoryPro started on port 9090");
        System.out.println("  Open: http://localhost:9090/login");
        System.out.println("  Credentials: admin/admin123  staff/staff123");
    }
}