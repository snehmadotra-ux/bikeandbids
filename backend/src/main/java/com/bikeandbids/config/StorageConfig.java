package com.bikeandbids.config;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class StorageConfig {

    @Bean
    public Path mediaStorageRoot(@Value("${app.storage.local-dir:./uploads}") String localDir) {
        return Path.of(localDir).toAbsolutePath().normalize();
    }
}
