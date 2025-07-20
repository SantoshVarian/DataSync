package com.datasyncerx.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.PropertySource;
import org.springframework.context.annotation.Lazy;

import javax.sql.DataSource;
import org.springframework.boot.jdbc.DataSourceBuilder;
import java.util.HashMap;
import java.util.Map;

@Configuration
@PropertySource("classpath:application-dev.properties")
@PropertySource("classpath:application-qa.properties")
@PropertySource("classpath:application-stg.properties")
public class DatabaseConfig {

    @Value("${snowflake.url:jdbc:snowflake://demo.snowflakecomputing.com}")
    private String defaultUrl;

    @Value("${snowflake.username:demo}")
    private String username;

    @Value("${snowflake.password:demo}")
    private String password;

    @Value("${snowflake.role:}")
    private String role;

    @Value("${snowflake.schema:}")
    private String schema;

    private String driverClassName = "net.snowflake.client.jdbc.SnowflakeDriver";

    // Environment specific configurations with explicit values
    // DEV Environment
    private final String devUrl = "jdbc:snowflake://variananalytics_eng.switzerland-north.azure.snowflakecomputing.com";
    private final String devUsername = "Datasync";
    private final String devPassword = "Datasyncerx@1234";

    // QA Environment  
    private final String qaUrl = "jdbc:snowflake://shs-varian_qa_azure_eastus.snowflakecomputing.com";
    private final String qaUsername = "Datasyncqa";
    private final String qaPassword = "Datasyncerx@1234qa";

    // STG Environment
    private final String stgUrl = "jdbc:snowflake://shs-varian_stg_azure_eastus.snowflakecomputing.com";
    private final String stgUsername = "Datasync";
    private final String stgPassword = "Datasyncstgerx@1234";

    @Bean
    @Primary
    public DataSource defaultDataSource() {
        DataSourceBuilder<?> builder = DataSourceBuilder.create()
                .url(defaultUrl)
                .username(username)
                .password(password)
                .driverClassName(driverClassName);
        
        // Build DataSource with Snowflake-specific properties
        return builder.build();
    }

    @Bean
    public Map<String, DataSource> environmentDataSources() {
        Map<String, DataSource> dataSources = new HashMap<>();
        
        // Development DataSource
        dataSources.put("dev", DataSourceBuilder.create()
                .url(devUrl)
                .username(devUsername)
                .password(devPassword)
                .driverClassName(driverClassName)
                .build());
        
        // QA DataSource
        dataSources.put("qa", DataSourceBuilder.create()
                .url(qaUrl)
                .username(qaUsername)
                .password(qaPassword)
                .driverClassName(driverClassName)
                .build());
        
        // Staging DataSource
        dataSources.put("stg", DataSourceBuilder.create()
                .url(stgUrl)
                .username(stgUsername)
                .password(stgPassword)
                .driverClassName(driverClassName)
                .build());
        
        return dataSources;
    }

    // Individual DataSource beans for each environment
    @Bean(name = "devDataSource")
    @Lazy(false)
    public DataSource devDataSource() {
        System.out.println("=== Creating DEV DataSource ===");
        System.out.println("DEV URL: " + devUrl);
        System.out.println("DEV Username: " + devUsername);
        
        DataSource ds = DataSourceBuilder.create()
                .url(devUrl)
                .username(devUsername)
                .password(devPassword)
                .driverClassName(driverClassName)
                .build();
        System.out.println("DEV DataSource created successfully");
        return ds;
    }

    @Bean(name = "qaDataSource")
    @Lazy(false)
    public DataSource qaDataSource() {
        System.out.println("=== Creating QA DataSource ===");
        System.out.println("QA URL: " + qaUrl);
        System.out.println("QA Username: " + qaUsername);
        
        DataSource ds = DataSourceBuilder.create()
                .url(qaUrl)
                .username(qaUsername)
                .password(qaPassword)
                .driverClassName(driverClassName)
                .build();
        System.out.println("QA DataSource created successfully");
        return ds;
    }

    @Bean(name = "stgDataSource") 
    @Lazy(false)
    public DataSource stgDataSource() {
        System.out.println("=== Creating STG DataSource ===");
        System.out.println("STG URL: " + stgUrl);
        System.out.println("STG Username: " + stgUsername);
        
        DataSource ds = DataSourceBuilder.create()
                .url(stgUrl)
                .username(stgUsername)
                .password(stgPassword)
                .driverClassName(driverClassName)
                .build();
        System.out.println("STG DataSource created successfully");
        return ds;
    }

    // Initialize all environment DataSources at startup
    @Bean
    public String initializeDataSources() {
        System.out.println("=== Initializing All Environment DataSources ===");
        try {
            // Force creation of all DataSource beans
            devDataSource();
            qaDataSource(); 
            stgDataSource();
            System.out.println("=== All DataSources initialized successfully ===");
        } catch (Exception e) {
            System.err.println("=== Error initializing DataSources: " + e.getMessage() + " ===");
            e.printStackTrace();
        }
        return "DataSources initialized";
    }
}
