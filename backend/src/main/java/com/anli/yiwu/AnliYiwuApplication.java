package com.anli.yiwu;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.anli.yiwu.mapper")
public class AnliYiwuApplication {

    public static void main(String[] args) {
        SpringApplication.run(AnliYiwuApplication.class, args);
    }
}
