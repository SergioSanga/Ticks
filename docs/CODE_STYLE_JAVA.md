# Code Style Guide - Java

Guía de estilo de código para proyectos Java del equipo de desarrollo.

---

## Índice

- [1. Nomenclatura](#1-nomenclatura)
  - [1.1 Clases e Interfaces](#11-clases-e-interfaces)
  - [1.2 Métodos](#12-métodos)
  - [1.3 Variables](#13-variables)
  - [1.4 Constantes](#14-constantes)
  - [1.5 Paquetes](#15-paquetes)
- [2. Formato de Código](#2-formato-de-código)
  - [2.1 Indentación](#21-indentación)
  - [2.2 Longitud de Línea](#22-longitud-de-línea)
  - [2.3 Llaves](#23-llaves)
  - [2.4 Espacios en Blanco](#24-espacios-en-blanco)
- [3. Estructura de Clases](#3-estructura-de-clases)
  - [3.1 Orden de los Miembros](#31-orden-de-los-miembros)
  - [3.2 Imports](#32-imports)
- [4. Documentación y Comentarios](#4-documentación-y-comentarios)
  - [4.1 Javadoc](#41-javadoc)
  - [4.2 Comentarios en Línea](#42-comentarios-en-línea)
- [5. Buenas Prácticas](#5-buenas-prácticas)
  - [5.1 Manejo de Excepciones](#51-manejo-de-excepciones)
  - [5.2 Uso de Optional](#52-uso-de-optional)
  - [5.3 Streams y Lambdas](#53-streams-y-lambdas)
- [6. Patrones Comunes](#6-patrones-comunes)
  - [6.1 Builder Pattern](#61-builder-pattern)
  - [6.2 Singleton](#62-singleton)

---

## 1. Nomenclatura

### 1.1 Clases e Interfaces

Las clases e interfaces deben usar **PascalCase** (UpperCamelCase).

#### Correcto

```java
public class UserService {
    // ...
}

public interface PaymentGateway {
    // ...
}

public class HttpRequestHandler {
    // ...
}

public abstract class AbstractRepository {
    // ...
}
```

#### Incorrecto

```java
// Usar camelCase - incorrecto
public class userService {
    // ...
}

// Usar snake_case - incorrecto
public class User_Service {
    // ...
}

// Usar abreviaciones no claras - incorrecto
public class UsrSvc {
    // ...
}

// Todo en mayúsculas - incorrecto
public class USERSERVICE {
    // ...
}
```

---

### 1.2 Métodos

Los métodos deben usar **camelCase** y comenzar con un verbo que describa la acción.

#### Correcto

```java
public User findUserById(Long id) {
    // ...
}

public void saveOrder(Order order) {
    // ...
}

public boolean isActive() {
    // ...
}

public List<Product> getAllProducts() {
    // ...
}

public void calculateTotalPrice() {
    // ...
}
```

#### Incorrecto

```java
// Usar PascalCase - incorrecto
public User FindUserById(Long id) {
    // ...
}

// Usar snake_case - incorrecto
public void save_order(Order order) {
    // ...
}

// No usar verbo - incorrecto
public boolean active() {
    // ...
}

// Nombre no descriptivo - incorrecto
public List<Product> data() {
    // ...
}

// Abreviaciones confusas - incorrecto
public void calcTotPrc() {
    // ...
}
```

---

### 1.3 Variables

Las variables deben usar **camelCase** y tener nombres descriptivos.

#### Correcto

```java
String userName = "john_doe";
int totalAmount = 100;
List<Order> pendingOrders = new ArrayList<>();
boolean isEnabled = true;
LocalDateTime createdAt = LocalDateTime.now();
```

#### Incorrecto

```java
// Usar PascalCase - incorrecto
String UserName = "john_doe";

// Usar snake_case - incorrecto
int total_amount = 100;

// Nombres de una sola letra (excepto en loops) - incorrecto
List<Order> o = new ArrayList<>();

// Abreviaciones no claras - incorrecto
boolean en = true;

// Nombres genéricos - incorrecto
LocalDateTime date1 = LocalDateTime.now();
```

---

### 1.4 Constantes

Las constantes deben usar **SCREAMING_SNAKE_CASE** (mayúsculas con guiones bajos).

#### Correcto

```java
public static final int MAX_RETRY_ATTEMPTS = 3;
public static final String DEFAULT_ENCODING = "UTF-8";
public static final double TAX_RATE = 0.16;
private static final Logger LOGGER = LoggerFactory.getLogger(MyClass.class);
public static final String API_BASE_URL = "https://api.example.com";
```

#### Incorrecto

```java
// Usar camelCase - incorrecto
public static final int maxRetryAttempts = 3;

// Usar PascalCase - incorrecto
public static final String DefaultEncoding = "UTF-8";

// Sin modificadores static final - incorrecto
public double TAX_RATE = 0.16;

// Mezcla de estilos - incorrecto
private static final Logger logger = LoggerFactory.getLogger(MyClass.class);
```

---

### 1.5 Paquetes

Los paquetes deben usar **minúsculas** sin guiones bajos ni caracteres especiales.

#### Correcto

```java
package com.company.project.service;
package com.company.project.repository;
package com.company.project.controller.api;
package com.company.project.util;
```

#### Incorrecto

```java
// Usar mayúsculas - incorrecto
package com.company.project.Service;

// Usar guiones bajos - incorrecto
package com.company.project.user_service;

// Usar guiones - incorrecto
package com.company.project.user-service;

// Usar camelCase - incorrecto
package com.company.project.userService;
```

---

## 2. Formato de Código

### 2.1 Indentación

Usar **4 espacios** para la indentación. No usar tabs.

#### Correcto

```java
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }
}
```

#### Incorrecto

```java
public class UserService {
  private final UserRepository userRepository; // 2 espacios - incorrecto

    public UserService(UserRepository userRepository) {
            this.userRepository = userRepository; // 12 espacios - inconsistente
    }

public User findById(Long id) { // Sin indentación - incorrecto
return userRepository.findById(id);
}
}
```

---

### 2.2 Longitud de Línea

La longitud máxima de línea debe ser de **120 caracteres**.

#### Correcto

```java
// Dividir líneas largas apropiadamente
public ResponseEntity<List<UserDto>> findUsersByDepartmentAndStatus(
        String department,
        UserStatus status,
        Pageable pageable) {
    return ResponseEntity.ok(userService.findByDepartmentAndStatus(department, status, pageable));
}

// Encadenar métodos con saltos de línea
List<String> names = users.stream()
        .filter(user -> user.isActive())
        .map(User::getName)
        .sorted()
        .collect(Collectors.toList());
```

#### Incorrecto

```java
// Línea demasiado larga - incorrecto
public ResponseEntity<List<UserDto>> findUsersByDepartmentAndStatus(String department, UserStatus status, Pageable pageable) {
    return ResponseEntity.ok(userService.findByDepartmentAndStatus(department, status, pageable));
}

// Todo en una línea - incorrecto
List<String> names = users.stream().filter(user -> user.isActive()).map(User::getName).sorted().collect(Collectors.toList());
```

---

### 2.3 Llaves

Usar el estilo **K&R** (Kernighan & Ritchie): la llave de apertura va en la misma línea.

#### Correcto

```java
public class UserService {

    public void processUser(User user) {
        if (user != null) {
            validateUser(user);
        } else {
            throw new IllegalArgumentException("User cannot be null");
        }

        for (Role role : user.getRoles()) {
            processRole(role);
        }

        while (hasMoreTasks()) {
            executeTask();
        }
    }
}
```

#### Incorrecto

```java
// Estilo Allman - incorrecto para Java
public class UserService
{
    public void processUser(User user)
    {
        if (user != null)
        {
            validateUser(user);
        }
        else
        {
            throw new IllegalArgumentException("User cannot be null");
        }
    }
}

// Omitir llaves en bloques de una línea - incorrecto
if (user != null)
    validateUser(user);
else
    throw new IllegalArgumentException("User cannot be null");
```

---

### 2.4 Espacios en Blanco

#### Correcto

```java
// Espacio después de palabras clave
if (condition) {
    // ...
}

for (int i = 0; i < 10; i++) {
    // ...
}

// Espacio alrededor de operadores
int result = a + b;
boolean isValid = value > 0 && value < 100;

// Espacio después de comas
public void method(String param1, int param2, boolean param3) {
    // ...
}

// Sin espacio antes de paréntesis en llamadas a métodos
String name = user.getName();
List<User> users = repository.findAll();
```

#### Incorrecto

```java
// Sin espacio después de palabras clave - incorrecto
if(condition){
    // ...
}

for(int i=0;i<10;i++){
    // ...
}

// Sin espacio alrededor de operadores - incorrecto
int result=a+b;
boolean isValid=value>0&&value<100;

// Sin espacio después de comas - incorrecto
public void method(String param1,int param2,boolean param3) {
    // ...
}

// Espacio antes de paréntesis - incorrecto
String name = user.getName ();
List<User> users = repository.findAll ();
```

---

## 3. Estructura de Clases

### 3.1 Orden de los Miembros

Los miembros de una clase deben seguir este orden:

1. Constantes estáticas (`static final`)
2. Variables estáticas
3. Variables de instancia
4. Constructores
5. Métodos públicos
6. Métodos protegidos
7. Métodos privados
8. Clases internas

#### Correcto

```java
public class UserService {

    // 1. Constantes estáticas
    private static final Logger LOGGER = LoggerFactory.getLogger(UserService.class);
    private static final int MAX_ATTEMPTS = 3;

    // 2. Variables estáticas
    private static int instanceCount = 0;

    // 3. Variables de instancia
    private final UserRepository userRepository;
    private final EmailService emailService;

    // 4. Constructores
    public UserService(UserRepository userRepository, EmailService emailService) {
        this.userRepository = userRepository;
        this.emailService = emailService;
        instanceCount++;
    }

    // 5. Métodos públicos
    public User findById(Long id) {
        LOGGER.info("Finding user by id: {}", id);
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    public User save(User user) {
        validateUser(user);
        return userRepository.save(user);
    }

    // 6. Métodos protegidos
    protected void notifyUser(User user) {
        emailService.sendNotification(user.getEmail());
    }

    // 7. Métodos privados
    private void validateUser(User user) {
        if (user.getName() == null || user.getName().isEmpty()) {
            throw new ValidationException("Name is required");
        }
    }
}
```

#### Incorrecto

```java
public class UserService {

    private final UserRepository userRepository;

    // Método privado antes de constructor - incorrecto
    private void validateUser(User user) {
        // ...
    }

    private static final Logger LOGGER = LoggerFactory.getLogger(UserService.class); // Constante después de variable - incorrecto

    public User findById(Long id) {
        // ...
    }

    private final EmailService emailService; // Variable entre métodos - incorrecto

    public UserService(UserRepository userRepository, EmailService emailService) { // Constructor después de métodos - incorrecto
        this.userRepository = userRepository;
        this.emailService = emailService;
    }
}
```

---

### 3.2 Imports

- No usar imports con wildcard (`*`)
- Agrupar imports por tipo
- Orden: java.*, javax.*, org.*, com.*, imports estáticos

#### Correcto

```java
package com.company.project.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import javax.validation.Valid;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.company.project.entity.User;
import com.company.project.repository.UserRepository;

import static org.springframework.http.HttpStatus.OK;
```

#### Incorrecto

```java
package com.company.project.service;

// Usar wildcard - incorrecto
import java.util.*;
import org.springframework.*;

// Imports sin organizar - incorrecto
import com.company.project.entity.User;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import java.util.List;
import javax.validation.Valid;

// Import estático mezclado - incorrecto
import static org.springframework.http.HttpStatus.OK;
import com.company.project.repository.UserRepository;
```

---

## 4. Documentación y Comentarios

### 4.1 Javadoc

Usar Javadoc para clases públicas, métodos públicos y APIs.

#### Correcto

```java
/**
 * Servicio para la gestión de usuarios del sistema.
 * Proporciona operaciones CRUD y validaciones de negocio.
 *
 * @author Equipo de Desarrollo
 * @version 1.0
 * @since 2024-01-01
 */
@Service
public class UserService {

    /**
     * Busca un usuario por su identificador único.
     *
     * @param id el identificador único del usuario
     * @return el usuario encontrado
     * @throws UserNotFoundException si no se encuentra el usuario
     */
    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    /**
     * Guarda un nuevo usuario en el sistema.
     *
     * @param user el usuario a guardar, no puede ser null
     * @return el usuario guardado con su ID asignado
     * @throws ValidationException si el usuario no cumple las validaciones
     * @throws DuplicateEmailException si el email ya existe
     */
    public User save(User user) {
        validateUser(user);
        return userRepository.save(user);
    }
}
```

#### Incorrecto

```java
/**
 * UserService
 */  // Javadoc sin información útil - incorrecto
@Service
public class UserService {

    // Este método busca un usuario  // Comentario simple en lugar de Javadoc - incorrecto
    public User findById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    /**
     * save
     * @param user
     * @return
     */  // Javadoc incompleto sin descripción - incorrecto
    public User save(User user) {
        validateUser(user);
        return userRepository.save(user);
    }
}
```

---

### 4.2 Comentarios en Línea

Usar comentarios solo cuando el código no es autoexplicativo.

#### Correcto

```java
public void processPayment(Payment payment) {
    // Aplicar descuento del 10% para clientes premium (regla de negocio RN-2024-001)
    if (payment.getCustomer().isPremium()) {
        payment.applyDiscount(0.10);
    }

    // Reintentar hasta 3 veces debido a inestabilidad del gateway externo
    int attempts = 0;
    while (attempts < MAX_RETRY_ATTEMPTS) {
        try {
            paymentGateway.process(payment);
            break;
        } catch (GatewayTimeoutException e) {
            attempts++;
        }
    }
}
```

#### Incorrecto

```java
public void processPayment(Payment payment) {
    // Verificar si es premium
    if (payment.getCustomer().isPremium()) { // Comentarios obvios que no aportan - incorrecto
        // Aplicar descuento
        payment.applyDiscount(0.10); // 10% de descuento
    }

    // Inicializar contador
    int attempts = 0; // variable attempts
    // Loop while
    while (attempts < MAX_RETRY_ATTEMPTS) { // mientras attempts sea menor que MAX_RETRY_ATTEMPTS
        try {
            // Procesar pago
            paymentGateway.process(payment);
            // Salir del loop
            break;
        } catch (GatewayTimeoutException e) {
            // Incrementar attempts
            attempts++; // sumar 1
        }
    }
}
```

---

## 5. Buenas Prácticas

### 5.1 Manejo de Excepciones

#### Correcto

```java
public User findById(Long id) {
    try {
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException("User not found with id: " + id));
    } catch (DataAccessException e) {
        LOGGER.error("Database error while finding user with id: {}", id, e);
        throw new ServiceException("Error accessing database", e);
    }
}

// Excepciones específicas y con contexto
public void processFile(String path) throws FileProcessingException {
    try {
        byte[] content = Files.readAllBytes(Paths.get(path));
        processContent(content);
    } catch (IOException e) {
        throw new FileProcessingException("Failed to process file: " + path, e);
    }
}

// Try-with-resources para recursos
public String readFile(String path) throws IOException {
    try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
        return reader.lines().collect(Collectors.joining("\n"));
    }
}
```

#### Incorrecto

```java
// Capturar Exception genérica - incorrecto
public User findById(Long id) {
    try {
        return userRepository.findById(id).orElse(null);
    } catch (Exception e) {
        e.printStackTrace(); // No usar printStackTrace - incorrecto
        return null; // Retornar null silenciosamente - incorrecto
    }
}

// Ignorar excepciones - incorrecto
public void processFile(String path) {
    try {
        byte[] content = Files.readAllBytes(Paths.get(path));
        processContent(content);
    } catch (IOException e) {
        // TODO: handle exception  // Bloque catch vacío - incorrecto
    }
}

// No cerrar recursos - incorrecto
public String readFile(String path) throws IOException {
    BufferedReader reader = new BufferedReader(new FileReader(path));
    return reader.lines().collect(Collectors.joining("\n"));
    // El reader nunca se cierra - memory leak
}
```

---

### 5.2 Uso de Optional

#### Correcto

```java
// Usar Optional para retornos que pueden ser nulos
public Optional<User> findByEmail(String email) {
    return userRepository.findByEmail(email);
}

// Manejar Optional correctamente
public UserDto getUserDto(String email) {
    return findByEmail(email)
            .map(this::toDto)
            .orElseThrow(() -> new UserNotFoundException("User not found: " + email));
}

// Usar orElseGet para valores default costosos
public User getOrCreateUser(String email) {
    return findByEmail(email)
            .orElseGet(() -> createDefaultUser(email));
}

// Encadenar operaciones con Optional
public String getUserDisplayName(Long userId) {
    return findById(userId)
            .map(User::getProfile)
            .map(Profile::getDisplayName)
            .orElse("Anonymous");
}
```

#### Incorrecto

```java
// Usar Optional como parámetro - incorrecto
public void updateUser(Optional<User> user) {
    // ...
}

// Usar Optional.get() sin verificar - incorrecto
public User findByEmail(String email) {
    Optional<User> user = userRepository.findByEmail(email);
    return user.get(); // Puede lanzar NoSuchElementException
}

// Usar isPresent + get en lugar de métodos funcionales - incorrecto
public UserDto getUserDto(String email) {
    Optional<User> user = findByEmail(email);
    if (user.isPresent()) {
        return toDto(user.get());
    } else {
        throw new UserNotFoundException("User not found: " + email);
    }
}

// Usar orElse con método costoso - incorrecto (se ejecuta siempre)
public User getOrCreateUser(String email) {
    return findByEmail(email)
            .orElse(createDefaultUser(email)); // createDefaultUser se ejecuta siempre
}
```

---

### 5.3 Streams y Lambdas

#### Correcto

```java
// Usar streams para transformaciones
List<String> activeUserEmails = users.stream()
        .filter(User::isActive)
        .map(User::getEmail)
        .sorted()
        .collect(Collectors.toList());

// Usar method references cuando sea posible
List<String> names = users.stream()
        .map(User::getName)
        .collect(Collectors.toList());

// Agrupar y agregar
Map<Department, Long> usersByDepartment = users.stream()
        .collect(Collectors.groupingBy(
                User::getDepartment,
                Collectors.counting()
        ));

// Lambdas simples en una línea
users.forEach(user -> sendNotification(user));

// Lambdas complejas con bloques
users.stream()
        .filter(user -> {
            boolean isActive = user.isActive();
            boolean hasEmail = user.getEmail() != null;
            return isActive && hasEmail;
        })
        .forEach(this::processUser);
```

#### Incorrecto

```java
// Usar for loop cuando stream es más legible - incorrecto para colecciones simples
List<String> activeUserEmails = new ArrayList<>();
for (User user : users) {
    if (user.isActive()) {
        activeUserEmails.add(user.getEmail());
    }
}
Collections.sort(activeUserEmails);

// Lambda en lugar de method reference - incorrecto cuando hay method reference disponible
List<String> names = users.stream()
        .map(user -> user.getName())
        .collect(Collectors.toList());

// Stream muy complejo difícil de leer - incorrecto, dividir en pasos
Map<String, List<Order>> result = orders.stream().filter(o -> o.getStatus() == Status.COMPLETED).filter(o -> o.getTotal() > 100).collect(Collectors.groupingBy(o -> o.getCustomer().getRegion(), Collectors.mapping(o -> o, Collectors.toList())));

// Modificar estado externo en lambdas - incorrecto
List<User> processed = new ArrayList<>();
users.stream()
        .filter(User::isActive)
        .forEach(user -> processed.add(user)); // Efecto secundario - incorrecto
```

---

## 6. Patrones Comunes

### 6.1 Builder Pattern

#### Correcto

```java
public class User {
    private final Long id;
    private final String name;
    private final String email;
    private final LocalDateTime createdAt;

    private User(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.email = builder.email;
        this.createdAt = builder.createdAt;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Long id;
        private String name;
        private String email;
        private LocalDateTime createdAt;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder email(String email) {
            this.email = email;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public User build() {
            return new User(this);
        }
    }

    // Getters...
}

// Uso
User user = User.builder()
        .id(1L)
        .name("John Doe")
        .email("john@example.com")
        .createdAt(LocalDateTime.now())
        .build();
```

#### Incorrecto

```java
// Constructor con muchos parámetros - incorrecto
public class User {
    public User(Long id, String name, String email, String phone,
                String address, LocalDateTime createdAt, LocalDateTime updatedAt,
                Boolean isActive, String department) {
        // Difícil de leer y mantener
    }
}

// Uso confuso - ¿qué es cada parámetro?
User user = new User(1L, "John", "john@example.com", "123456",
        "123 Main St", LocalDateTime.now(), null, true, "IT");
```

---

### 6.2 Singleton

#### Correcto

```java
// Singleton thread-safe con enum (recomendado)
public enum DatabaseConnection {
    INSTANCE;

    private Connection connection;

    public Connection getConnection() {
        if (connection == null) {
            connection = createConnection();
        }
        return connection;
    }

    private Connection createConnection() {
        // Crear conexión
        return null;
    }
}

// Uso
Connection conn = DatabaseConnection.INSTANCE.getConnection();

// Alternativa: Singleton con inicialización lazy thread-safe
public class ConfigurationManager {
    private static volatile ConfigurationManager instance;
    private final Properties properties;

    private ConfigurationManager() {
        this.properties = loadProperties();
    }

    public static ConfigurationManager getInstance() {
        if (instance == null) {
            synchronized (ConfigurationManager.class) {
                if (instance == null) {
                    instance = new ConfigurationManager();
                }
            }
        }
        return instance;
    }

    private Properties loadProperties() {
        // Cargar propiedades
        return new Properties();
    }
}
```

#### Incorrecto

```java
// Singleton sin thread-safety - incorrecto
public class ConfigurationManager {
    private static ConfigurationManager instance;

    public static ConfigurationManager getInstance() {
        if (instance == null) { // Race condition posible
            instance = new ConfigurationManager();
        }
        return instance;
    }
}

// Singleton con synchronized en método completo - ineficiente
public class ConfigurationManager {
    private static ConfigurationManager instance;

    public static synchronized ConfigurationManager getInstance() { // Lock innecesario después de inicialización
        if (instance == null) {
            instance = new ConfigurationManager();
        }
        return instance;
    }
}
```

---

## Referencias

- [Google Java Style Guide](https://google.github.io/styleguide/javaguide.html)
- [Oracle Code Conventions](https://www.oracle.com/java/technologies/javase/codeconventions-contents.html)
- [Effective Java - Joshua Bloch](https://www.oreilly.com/library/view/effective-java/9780134686097/)
