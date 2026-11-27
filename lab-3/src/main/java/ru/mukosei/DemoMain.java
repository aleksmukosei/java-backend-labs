package ru.mukosei;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import ru.mukosei.demo.AuthorServiceDemo;
import ru.mukosei.service.AuthorService;

public class DemoMain {
    public static void main(String[] args) {
        try (var context = new SpringApplicationBuilder(Main.class)
                .web(WebApplicationType.NONE)
                .run(args)) {
            new AuthorServiceDemo(context.getBean(AuthorService.class)).run();
        }
    }
}
