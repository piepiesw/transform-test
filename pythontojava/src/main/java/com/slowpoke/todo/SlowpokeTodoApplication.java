package com.slowpoke.todo;

import com.slowpoke.todo.service.McpClientService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Main Spring Boot application class for Slowpoke Todo application.
 * Migrated from Python Flask to Java Spring Boot.
 */
@SpringBootApplication
public class SlowpokeTodoApplication {
    private static final Logger logger = LoggerFactory.getLogger(SlowpokeTodoApplication.class);
    
    public static void main(String[] args) {
        SpringApplication.run(SlowpokeTodoApplication.class, args);
    }
    
    /**
     * CommandLineRunner to log startup message and MCP status.
     * Equivalent to Python's if __name__ == '__main__' block.
     */
    @Bean
    public CommandLineRunner startupLogger(McpClientService mcpClientService) {
        return args -> {
            logger.info("================================================================================");
            logger.info("🦥 Slowpoke server running at http://localhost:3000");
            logger.info("================================================================================");
            
            // Log MCP client status
            if (mcpClientService.isInitialized()) {
                logger.info("✅ MCP Outlook client initialized successfully");
            } else {
                logger.warn("⚠️  MCP Outlook client not initialized - Calendar features disabled");
            }
            
            logger.info("Application ready to accept requests");
        };
    }
}
