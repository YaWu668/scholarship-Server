package com.xk;

import com.cms.common.security.annotation.EnableCustomConfig;
import com.cms.common.security.annotation.EnableRyFeignClients;
import com.cms.common.swagger.annotation.EnableCustomSwagger2;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableCustomConfig
@EnableRyFeignClients
@MapperScan("com.xk.mapper")
@SpringBootApplication
@EnableScheduling
@EnableFeignClients(basePackages = {
        "com.xk.client",
        "com.cms.system.api"
})
@EnableAsync
public class ExamApplication {
    public static void main(String[] args) {
        SpringApplication.run(ExamApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  学生手册系统启动成功   ლ(´ڡ`ლ)ﾞ  \n" +
                " ________       ___    ___ ________  _________  _______   _____ ______    \n" +
                "|\\   ____\\\\     |\\  \\  /  /|\\   ____\\|\\___   ___\\\\  ___ \\ |\\   _ \\  _   \\   \n" +
                "\\ \\  \\___|_    \\ \\  \\/  / | \\  \\___\\|\\|___ \\  \\_\\ \\   __/|\\ \\  \\\\\\__\\ \\  \\  \n" +
                " \\ \\_____  \\    \\ \\    / / \\ \\_____  \\   \\ \\  \\ \\ \\  \\_|/_\\ \\  \\\\|__| \\  \\ \n" +
                "  \\|____|\\  \\    \\/  /  /   \\|____|\\  \\   \\ \\  \\ \\ \\  \\_|\\ \\ \\  \\    \\ \\  \\ \n" +
                "    ____\\_\\  \\ __/  / /       ____\\_\\  \\   \\ \\__\\ \\ \\_______\\ \\__\\    \\ \\__\\\n" +
                "   |\\_________\\\\___/ /       |\\_________\\   \\|__|  \\|_______|\\|__|     \\|__|\n" +
                "   \\|_________\\|___|/        \\|_________|                                  ");
    }
}
