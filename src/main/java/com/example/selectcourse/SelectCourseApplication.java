package com.example.selectcourse;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.selectcourse.mapper")
public class SelectCourseApplication {

    public static void main(String[] args) {
        SpringApplication.run(SelectCourseApplication.class, args);
    }
}
