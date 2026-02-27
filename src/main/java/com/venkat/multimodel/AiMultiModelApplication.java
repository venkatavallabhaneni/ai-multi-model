package com.venkat.multimodel;

import com.venkat.multimodel.config.GuardrailProperties;
import com.venkat.multimodel.config.LiteLlmProperties;
import com.venkat.multimodel.config.MilvusProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({LiteLlmProperties.class, MilvusProperties.class, GuardrailProperties.class})
public class AiMultiModelApplication {
    public static void main(String[] args) {
        SpringApplication.run(AiMultiModelApplication.class, args);
    }
}
