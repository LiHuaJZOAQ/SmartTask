package com.smarttask;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.smarttask.mapper")
public class SmarttaskApplication {
    public static void main(String[] args) {
        SpringApplication.run(SmarttaskApplication.class, args);
    }
}