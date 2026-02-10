# Slowpoke Todo Application - Java Spring Boot Edition

🦥 A Spring Boot migration of the Python Flask Slowpoke Todo application with AWS Bedrock AI integration and Microsoft Outlook calendar synchronization.

## Features

- ✅ Todo CRUD operations with JSON file storage
- 📅 Microsoft Outlook calendar integration via MCP (Model Context Protocol)
- 🤖 AI-powered schedule suggestions using AWS Bedrock (Claude 3.5 Sonnet)
- 🌐 RESTful API with CORS support
- 🎨 Responsive web UI with Korean language support

## Technology Stack

- **Framework:** Spring Boot 3.2.0
- **Language:** Java 17
- **Build Tool:** Maven
- **AWS Services:** Bedrock Runtime (Claude 3.5 Sonnet)
- **Calendar Integration:** MCP (Model Context Protocol) for Outlook
- **JSON Processing:** Jackson
- **Testing:** JUnit 5, Mockito, Spring Boot Test

## Prerequisites

- Java 17 or higher
- Maven 3.6+
- AWS credentials configured (for Bedrock integration)
- MCP Outlook server (optional, for calendar features)

## Configuration

Configure the application by editing `src/main/resources/application.properties`:

```properties
# Server Configuration
server.port=3000

# AWS Configuration
aws.region=us-west-2

# MCP Configuration
mcp.outlook.command=/path/to/aws-outlook-mcp

# Application Configuration
app.todos.file=todos.json
```

## Building the Application

```bash
# Clean and compile
mvn clean compile

# Run tests
mvn test

# Package the application
mvn package
```

## Running the Application

```bash
# Using Maven
mvn spring-boot:run

# Or run the JAR file
java -jar target/slowpoke-todo-1.0.0.jar
```

The application will start on `http://localhost:3000`

## API Endpoints

### Todo Management

- `GET /api/todos` - Get all todos
- `POST /api/todos` - Create a new todo
- `DELETE /api/todos/{id}` - Delete a todo
- `PATCH /api/todos/{id}` - Update a todo

### Calendar Integration

- `GET /api/calendar/events` - Get calendar events
  - Query params: `startDate`, `endDate` (optional, defaults to today + 7 days)
- `POST /api/calendar/create` - Create a calendar event

### AI Schedule Suggestions

- `POST /api/schedule/suggest` - Get AI-powered time slot recommendations
  - Request body: `{ "duration": 60, "priority": "normal", "deadline": "2024-12-31T10:00:00Z" }`

## Project Structure

```
src/
├── main/
│   ├── java/com/slowpoke/todo/
│   │   ├── SlowpokeTodoApplication.java    # Main application class
│   │   ├── controller/                      # REST controllers
│   │   │   ├── TodoController.java
│   │   │   ├── CalendarController.java
│   │   │   └── ScheduleController.java
│   │   ├── service/                         # Business logic
│   │   │   ├── TodoService.java
│   │   │   ├── BedrockService.java
│   │   │   └── McpClientService.java
│   │   ├── model/                           # Data models
│   │   │   ├── Todo.java
│   │   │   └── TodosData.java
│   │   ├── config/                          # Configuration classes
│   │   │   ├── AwsConfig.java
│   │   │   ├── WebConfig.java
│   │   │   ├── JacksonConfig.java
│   │   │   └── AsyncConfig.java
│   │   └── exception/                       # Exception handling
│   │       └── GlobalExceptionHandler.java
│   └── resources/
│       ├── application.properties          # Application configuration
│       └── static/                         # Static web files
│           ├── index.html
│           ├── style.css
│           └── app.js
└── test/                                   # Unit and integration tests
```

## Migration Notes

This application is a direct migration from Python Flask to Java Spring Boot with the following key transformations:

- **Flask routes** → Spring `@RestController` with `@GetMapping`, `@PostMapping`, etc.
- **Flask-CORS** → Spring `WebMvcConfigurer` with CORS configuration
- **Python asyncio** → Java `CompletableFuture` and `@Async` (optional)
- **Boto3 AWS SDK** → AWS SDK for Java v2
- **Python json + pathlib** → Jackson `ObjectMapper` + Java NIO `Files` API
- **Python MCP client** → Java `ProcessBuilder` with stdio transport

## Testing

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=TodoServiceTest

# Run with coverage (requires JaCoCo plugin)
mvn test jacoco:report
```

## Troubleshooting

### Calendar features not working

If you see `⚠️ MCP Outlook client not initialized`, ensure:
1. The MCP server path is correct in `application.properties`
2. The MCP server executable exists and has execute permissions
3. AWS Outlook MCP dependencies are installed

### AWS Bedrock errors

Ensure:
1. AWS credentials are properly configured (`~/.aws/credentials` or environment variables)
2. Your AWS account has access to Bedrock in the configured region
3. The Claude model is available in your region

## License

This application is migrated from the original Python Flask implementation.

## Contributing

Pull requests are welcome. For major changes, please open an issue first to discuss proposed changes.
