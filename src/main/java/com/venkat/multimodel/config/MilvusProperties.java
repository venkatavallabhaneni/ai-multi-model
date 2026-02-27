package com.venkat.multimodel.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "milvus")
public class MilvusProperties {

    private String baseUrl;
    private String collectionName;
    private int vectorDimensions;
}
