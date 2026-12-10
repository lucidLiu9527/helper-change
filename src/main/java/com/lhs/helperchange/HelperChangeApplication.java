package com.lhs.helperchange;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.lhs.helperchange.mapper")
public class HelperChangeApplication {

    public static void main(String[] args) {
        SpringApplication.run(HelperChangeApplication.class, args);
    }
}
