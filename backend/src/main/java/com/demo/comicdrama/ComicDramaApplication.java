package com.demo.comicdrama;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@MapperScan("com.demo.comicdrama.mapper")
@EnableAsync
public class ComicDramaApplication {
    public static void main(String[] args) {
        SpringApplication.run(ComicDramaApplication.class, args);
    }
}
