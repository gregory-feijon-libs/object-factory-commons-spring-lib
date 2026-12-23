# object-factory-commons-spring-lib

Reusable Java utilities for reflection, type inspection, enum lookup, field access and static Spring bean lookup.
It is the base module of the `object-factory` family: `serializer-provider-spring-lib` and
`object-factory-util-spring-lib` build on top of it.

## Compatibility

| Library version | Java | Spring Boot            | Spring Framework | Branch            | Status      |
|-----------------|------|------------------------|------------------|-------------------|-------------|
| 4.x             | 25+  | 4.x (built with 4.2.1) | 7.x (7.1.1)      | `main`/`develop`  | active      |
| 3.x             | 21+  | 3.5.x                  | 6.2.x            | `maintenance/3.x` | maintenance |

This branch (`maintenance/3.x`) holds the 3.x line, for Java 21+ and Spring Boot 3.5.x. It is in maintenance: it only
receives fixes and security updates (CVEs). New development happens in the 4.x line (Java 25+ / Spring Boot 4.x).
Both lines share the same coordinates, packages and API.

## Maven

```xml
<dependency>
    <groupId>io.github.gregoryfeijon</groupId>
    <artifactId>object-factory-commons-spring-lib</artifactId>
    <version>3.0.1</version>
</dependency>
```

For Java 25 / Spring Boot 4.x, use `4.0.0` or later.

## Auto-configuration

`ObjectFactoryCommonsAutoConfiguration` is registered through
`META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and registers `FactoryUtil`.
To disable it:

```properties
spring.autoconfigure.exclude=io.github.gregoryfeijon.object.factory.commons.config.ObjectFactoryCommonsAutoConfiguration
```

`FactoryUtil` can also be registered by hand (as a component class or as a `@Bean` created with `new FactoryUtil()`).

## API overview

All utilities live in `io.github.gregoryfeijon.object.factory.commons`.

| Class                         | Purpose                                                                                         |
|-------------------------------|-------------------------------------------------------------------------------------------------|
| `utils.factory.FactoryUtil`   | Static access to Spring beans: `getBean`, `getBeanFromName`, `getBeansOfType`, `getBeanOptional`, `isContextInitialized` |
| `utils.ReflectionUtil`        | Getter/setter/method discovery, fields of a class hierarchy, `safeGet`, `removeNulls`           |
| `utils.ReflectionComparator`  | Compares objects by their getter values; filters lists                                          |
| `utils.DynamicAccessorUtil`   | Invokes getters/setters by name, with primitive/wrapper conversion                              |
| `utils.PropertyCopier`        | Copies matching properties between objects                                                      |
| `utils.ReflectionTypeUtil`    | Raw type resolution, simple/wrapper/collection/map checks, records, primitive default values     |
| `utils.FieldUtil`             | Reads and writes fields (including non-public ones) through a chain of strategies               |
| `utils.enums.EnumUtil`        | Enum lookup by property or by name                                                               |
| `exception.ApiException`      | Runtime exception thrown by the utilities                                                        |

## Changelog

### 3.0.1

- `FieldUtil.setProtectedFieldValue`/`getProtectedFieldValue` now write and read the exact `Field` received, also
  when it is a superclass field hidden by a field with the same name in a subclass. Before, a hidden `private` field
  was written by name, landing on the most derived field.
- When a field name is declared by more than one class of the target's hierarchy, the name-based setter/getter is
  skipped and the field is accessed directly, since that accessor could belong to another field with the same name.
  Fields with a unique name still go through their setter/getter first.

## License

MIT
