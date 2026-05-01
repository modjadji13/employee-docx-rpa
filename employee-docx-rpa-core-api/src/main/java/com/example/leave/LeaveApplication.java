package com.example.leave;

import com.example.leave.config.LeaveAgentProperties;
import com.example.leave.config.LeavePolicyProperties;
import com.example.leave.config.LeaveStorageProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({
        LeaveAgentProperties.class,
        LeaveStorageProperties.class,
        LeavePolicyProperties.class
})
public class LeaveApplication {

    public static void main(String[] args) {
        SpringApplication.run(LeaveApplication.class, args);
    }
}

