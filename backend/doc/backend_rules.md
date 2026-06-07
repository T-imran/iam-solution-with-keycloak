# Backend Rules

> This file is the coding contract for this project.
> Every rule here applies to all modules, all the time.
> AI models and developers must follow these rules without exception.
> If a rule needs to change, update this file and document why.

---

## Architecture Style

This is a **modular monolith** with clean layering inside each module.
We do NOT use formal hexagonal ports/adapters. We use the useful parts only:
- Clear module boundaries (outside code never reaches inside a module's repository directly)
- DTOs at the API surface, domain objects inside
- Services are the only public contract of a module

---

## Injection

**Constructor injection only. No exceptions.**

```java
// CORRECT
@Service
public class UserService {
    private final UserRepository userRepository;
    private final KeycloakSyncService keycloakSyncService;

    public UserService(UserRepository userRepository, KeycloakSyncService keycloakSyncService) {
        this.userRepository = userRepository;
        this.keycloakSyncService = keycloakSyncService;
    }
}

// WRONG - never do this
@Autowired
private UserRepository userRepository;
```

Why: Constructor injection makes dependencies explicit, testable, and visible at a glance.

---

## DTOs

**Entities never leave a module. DTOs travel across boundaries.**

- Every API request uses a `*Request` DTO
- Every API response uses a `*Response` DTO
- Mappers convert between entity and DTO — never do it inline in a controller or service
- Validation annotations (`@NotBlank`, `@Email`, etc.) belong on the Request DTO, not the entity

```java
// CORRECT - controller uses DTO
@PostMapping
public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) { }

// WRONG - never expose entity directly
@PostMapping
public ResponseEntity<UserEntity> createUser(@RequestBody UserEntity user) { }
```

---

## Layering Rules

Each module has exactly these layers, in order:

```
Controller  →  Service  →  Repository
                 ↓
              Mapper (entity ↔ DTO conversion)
```

Rules:
- Controllers call services only. Never repositories.
- Services call repositories and other services (within reason — see cross-module rules below).
- Repositories do data access only. No business logic.
- Mappers are stateless and do nothing except convert.

---

## Cross-Module Communication

**Modules talk to each other through services only. Never through repositories.**

```java
// CORRECT - UserService calls RoleService (public contract)
private final RoleService roleService;

// WRONG - UserService reaches into role module's repository
private final RoleRepository roleRepository;
```

If module A needs data from module B, module B's service exposes a method for it.
Keep cross-module calls minimal. If two modules are always talking to each other, reconsider the boundary.

---

## Exception Handling

All exceptions are handled in one place: a global `@RestControllerAdvice`.
No try-catch blocks in controllers. No swallowing exceptions in services.

Throw meaningful exceptions:
```java
throw new ResourceNotFoundException("User not found with id: " + userId);
throw new DuplicateResourceException("Username already exists: " + username);
```

The advice class maps these to proper HTTP responses.

---

## Validation

- Input validation: `@Valid` on request DTOs, constraints on DTO fields
- Business validation: inside the service method, throw a domain exception
- Never validate in the controller body manually

---

## Naming Conventions

| Thing | Convention | Example |
|---|---|---|
| Package | lowercase, dot-separated | `com.ums.modules.users` |
| Class | PascalCase | `UserService` |
| Method | camelCase, verb-first | `createUser`, `findUserById` |
| Variable | camelCase | `userResponse` |
| Constant | UPPER_SNAKE | `MAX_LOGIN_ATTEMPTS` |
| DTO (request) | `Create/Update/etc + Entity + Request` | `CreateUserRequest` |
| DTO (response) | `Entity + Response` | `UserResponse` |
| Repository | `Entity + Repository` | `UserRepository` |
| Mapper | `Entity + Mapper` | `UserMapper` |

---

## What We Do Not Do

- No `@Autowired` field injection
- No business logic in controllers
- No entity returned from controller methods
- No repository called from a controller
- No static classes holding business logic
- No premature abstraction (no interfaces for services unless there is a real reason)
- No microservices, no event buses, no message queues — until explicitly decided