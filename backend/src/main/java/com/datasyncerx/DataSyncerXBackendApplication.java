package com.datasyncerx;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;
import com.datasyncerx.config.SnowflakeProperties;

@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
@EnableCaching
@EnableConfigurationProperties(SnowflakeProperties.class)
public class DataSyncerXBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(DataSyncerXBackendApplication.class, args);
    }
}
