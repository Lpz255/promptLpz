package com.tishicigongchang.promptfactory;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@MapperScan({
    "com.tishicigongchang.promptfactory.user",
    "com.tishicigongchang.promptfactory.history"
})
@SpringBootApplication
public class PromptFactoryApplication {

    public static void main(String[] args) {
        SpringApplication.run(PromptFactoryApplication.class, args);
    }
}
