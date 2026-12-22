# Contexto do projeto object-factory-commons-spring-lib

> Mantido pelo agente requirements-planner. Última atualização: 2026-12-22 (tarefa upgrade-java-and-spring-version, revisão do plano: ecossistema A2/A3).

## Propósito
Biblioteca Java publicada no Maven Central como `io.github.gregoryfeijon:object-factory-commons-spring-lib`
(versão atual no pom: `3.0.0`, licença MIT). Reúne utilitários genéricos de reflection, enum, acesso a campos e
lookup estático de beans Spring. Não tem estado de negócio, não expõe endpoints nem acessa I/O.

Consumidores: somente projetos próprios do autor (por isso breaking changes de API são aceitáveis e já foram feitos,
ex.: split do `ReflectionUtil` na 3.0.0). Não há dependências upstream além do classpath Spring da aplicação
consumidora. Consumidores diretos conhecidos: `serializer-provider-spring-lib` (A2) e `object-factory-util-spring-lib`
(A3); ver "Ecossistema / libs relacionadas".

Linhas de versão planejadas: 3.x = Java 21 / Spring Boot 3.5.x (manutenção na branch `maintenance/3.x`);
4.0.0 = Java 25 / Spring Boot 4.2.1 (trabalho na branch `chore/upgrade-java-and-spring-version`).

## Stack
- Java 21 (`java.version`, usado em `maven.compiler.source/target/release` e no `<source>/<target>` do compiler plugin).
- **Sem parent POM e sem import de BOM do Spring Boot.** Cada versão é fixada à mão:
  - `org.springframework:spring-context` **6.2.19** (versão literal, não segue a propriedade do Boot).
  - `org.springframework.boot:spring-boot-autoconfigure` `${spring.starter.version}` = **3.5.16**.
  - `spring-boot-autoconfigure-processor` 3.5.16, `optional` (gera metadata de auto-config).
  - `spring-boot-starter-test` 3.5.16, `test` (traz JUnit Jupiter, AssertJ, Mockito, spring-test).
  - `lombok` `${lombok.version}` = 1.18.48, `provided` + `optional`; também em `annotationProcessorPaths`.
  - `slf4j-api` 2.0.20, `provided`.
  - `commons-lang3` 3.21.0 (compile — única dependência de runtime não-Spring).
  - `dependencyManagement`: import de `log4j-bom` 2.26.1 só para forçar versão sem CVE (GHSA-qv9r-c865-cp47) na
    transitiva do starter-test.
- Plugins de build (todos com versão explícita):
  - `maven-compiler-plugin` 3.16.0 (Lombok no annotation processor path; `showDeprecation=true` via propriedade).
  - `central-publishing-maven-plugin` 0.12.0 (`extensions=true`, `publishingServerId=central`).
  - `maven-source-plugin` 3.4.0 (`jar`), `maven-javadoc-plugin` 3.12.0 (`jar`, `failOnError=false`).
  - `jacoco-maven-plugin` `${jacoco.version}` = 0.8.16 (`prepare-agent` + `report` na fase `test`, saída em
    `target/site/jacoco`, excludes `**/config/**`, `**/exception/**`).
  - `sonar-maven-plugin` `${sonar.plugin.version}` = 5.8.0.7211.
  - **Surefire não é declarado**: vem do super-POM do Maven (wrapper aponta Maven 3.9.11). Não há `argLine` próprio;
    o `argLine` é o que o JaCoCo `prepare-agent` injeta.
- Perfil `release`: só adiciona `maven-gpg-plugin` 3.2.8 (`sign` na fase `verify`, `--batch --pinentry-mode loopback`).
- `distributionManagement` aponta para `central.sonatype.com` (staging e snapshots), id `central`.
- Maven Wrapper 3.3.4 (`distributionType=only-script`), Maven 3.9.11.
- Rodar: `./mvnw clean verify` (build + testes + jacoco). Sempre usar `clean` (ver Armadilhas).

## Arquitetura
Pacote raiz `io.github.gregoryfeijon.object.factory.commons` (todos os pacotes têm `package-info.java` com javadoc):

```
commons
├── config/      ObjectFactoryCommonsAutoConfiguration  (@AutoConfiguration + @ComponentScan do pacote raiz)
├── exception/   ApiException (RuntimeException; ctors String, List<String>, Throwable, String+Throwable)
└── utils/
    ├── ReflectionUtil          descoberta de getters/setters/campos + safeGet/safeGetWithDefaultValue/removeNulls
    ├── ReflectionComparator    compareObjectsValues(...) por valores de getter; filterList
    ├── DynamicAccessorUtil     get/set dinâmico por nome de getter/setter, com conversão primitivo/wrapper
    ├── PropertyCopier          copyProperties(source, target[, ignore...]) casando getter/setter
    ├── ReflectionTypeUtil      getRawType, isSimpleType/isWrapperType/isCollection/isMap, records, defaultValueFor
    ├── FieldUtil               get/setProtectedFieldValue com cadeia de estratégias; verifyNull
    ├── ReflectionValidationUtil  package-private (NÃO é API pública): validações compartilhadas
    ├── enums/EnumUtil          getEnum/getEnumOrNull (por propriedade), getEnumByName/OrNull (com/sem case)
    └── factory/FactoryUtil     @Component ApplicationContextAware; lookup estático de beans
```

Dependências entre classes: `PropertyCopier` e `FieldUtil` delegam get/set a `DynamicAccessorUtil`; todas usam
`ReflectionValidationUtil`; `ReflectionComparator` usa `ReflectionUtil` para listar getters.

Classes de utilitário são `final` com `@NoArgsConstructor(access = PRIVATE)` (Lombok) e métodos `static`.
Única classe gerenciada pelo Spring: `FactoryUtil`.

## API pública
- `FactoryUtil` (static): `getBean(Class)`, `getBeanFromName(String, Class)`, `getBeansOfType(Class)`,
  `getBeanOptional(Class)`, `getBeanOptional(String, Class)`, `isContextInitialized()`. Contexto guardado em
  `static AtomicReference<ApplicationContext>` com CAS (primeiro contexto vence; um segundo diferente só gera `warn`).
  Erros viram `ApiException`; variantes `Optional` nunca lançam.
- `ReflectionUtil`, `ReflectionComparator`, `DynamicAccessorUtil`, `PropertyCopier`, `ReflectionTypeUtil`,
  `FieldUtil`, `EnumUtil` — ver árvore acima.
- `ApiException`.
- **Não existe** anotação `@ObjectConstructor` nem qualquer outra anotação pública neste repositório (verificado por
  busca no código em 2026-12-22). Ela mora na A3 (`object-factory-util-spring-lib`,
  `io.github.gregoryfeijon.object.factory.util.domain.annotation`).

## Auto-configuração
- `ObjectFactoryCommonsAutoConfiguration`: `@AutoConfiguration` (`org.springframework.boot.autoconfigure`) +
  `@ComponentScan(basePackages = "io.github.gregoryfeijon.object.factory.commons")`. Na prática só registra `FactoryUtil`.
- Registro: `src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`
  (uma linha, FQN da classe). **Não há `spring.factories`.**
- Classes Spring usadas no código principal:
  - Boot: apenas `org.springframework.boot.autoconfigure.AutoConfiguration`.
  - Framework: `context.annotation.ComponentScan`, `context.ApplicationContext`, `context.ApplicationContextAware`,
    `beans.BeansException`, `stereotype.Component`, `lang.NonNull` (em `FactoryUtil.setApplicationContext`),
    `util.CollectionUtils`, `util.StringUtils`, `util.ObjectUtils`, `util.ReflectionUtils`
    (`getAllDeclaredMethods` em `ReflectionUtil`).
- commons-lang3: `ClassUtils` (ReflectionTypeUtil, DynamicAccessorUtil), `reflect.FieldUtils` (FieldUtil).

## Jackson
**Nenhum uso de Jackson** (`com.fasterxml.jackson.*` ou `tools.jackson.*`) no código principal ou de teste, e nenhuma
dependência Jackson declarada. Também não há `javax.*`/`jakarta.*`. A migração para Jackson 3 não afeta o código desta
lib; só pode aparecer como transitiva de `spring-boot-starter-test` (escopo test). A configuração de Jackson da família
já mora na A2 (`serializer-provider-spring-lib`, `JacksonCustomizationAutoConfiguration`) e não usa nada desta lib.

## Ecossistema / libs relacionadas
Cadeia de consumo (em série, sempre por versões publicadas no Central, sem SNAPSHOT):
`object-factory-commons-spring-lib` (A1, esta) -> `serializer-provider-spring-lib` (A2) ->
`object-factory-util-spring-lib` (A3) -> `twil-cdr-lib-domain` 3.x (B) -> `twil-cdr-back-adapter` 2.0.0 (C).
Repositórios locais irmãos: `D:\Projetos\Java\pessoais\libs\spring\{serializer-provider,object-factory-util}-spring-lib`.
Levantamento feito em 2026-12-22 nas branches `release/3.0.0` (versão 3.0.0) das duas.

**Papéis**
- **A1**: utilitários de reflection/tipos/enum/campos e lookup estático de beans (`FactoryUtil`).
- **A2 `serializer-provider-spring-lib`**: serialização Gson/Jackson trocável em runtime (`SerializerProvider`,
  `SerializerAdapter`, `GsonAdapter`, `JacksonAdapter`), adapters/factories Gson, customização de Jackson
  (`JacksonCustomizationAutoConfiguration`: `EnumCustomizationModule` + `JsonExcludeIntrospector`, via
  `Jackson2ObjectMapperBuilderCustomizer`), clone binário com allowlist (`SerializationUtil`, `SafeObjectInputStream`).
  Auto-configs: `JacksonCustomizationAutoConfiguration` e `SerializerProviderAutoConfiguration` (esta inicializa o
  `SerializerProvider` num `ApplicationRunner`, com `@ComponentScan` só do pacote da A2).
- **A3 `object-factory-util-spring-lib`**: cópia profunda de objetos/coleções (`ObjectFactoryUtil` + `internal/**`),
  anotações `@ObjectConstructor`, `@ObjectCopyExclude`, `@ObjectCopyExclusions`, `@FieldCopyName`. Sem auto-config.

**Dependências entre elas** (versões literais, sem BOM, nas três): A2 declara
`io.github.gregoryfeijon:object-factory-commons-spring-lib:3.0.0`; A3 declara essa e
`io.github.gregoryfeijon:serializer-provider-spring-lib:3.0.0`. Ambas fixam `spring-context` 6.2.19 e starters Boot
3.5.16 (A2: `spring-boot-starter-json`; A3: `spring-boot-starter-validation`), Jackson 2.22.x (A2), Gson 2.15.0 (A2),
`hibernate-core` 6.6.59.Final `provided`.

**O que A2/A3 usam desta lib** (grep de `io.github.gregoryfeijon.object.factory.commons`):
- A2 main: `FactoryUtil.getBeansOfType` (beans `Gson` e `ObjectMapper`) e `FactoryUtil.getBean`
  (`SerializerProviderProperties`) em `SerializerProvider`; `EnumUtil.getEnumOrNull(Class, Function, Object)` em
  `SerializerProvider`; `ReflectionTypeUtil.isSimpleType` em `SafeObjectInputStream` — **é a allowlist de segurança da
  desserialização binária**: mudar o conjunto de `getWrapperTypes()`/`isSimpleType` muda o que a A2 aceita.
- A3 main: `FieldUtil.setProtectedFieldValue`/`getProtectedFieldValue` (cópia campo a campo; a A3 filtra só
  `static final`, então escreve em `final` de instância pelo caminho de deep reflection); `ReflectionUtil.getFieldsAsCollection(Object, Supplier)`
  (a **ordem** — classe concreta primeiro, depois superclasses — sustenta o mapeamento com field hiding);
  `ReflectionTypeUtil.getRawType`, `isClassMapCollection`, `isCollection`, `isPrimitiveOrEnum`, `isWrapperType`,
  `isSimpleType`, `defaultValueFor`.
- Testes de A2 (3 classes) e A3 (6 classes): registram `FactoryUtil` à mão, como classe de componente em
  `@SpringBootTest(classes = {FactoryUtil.class, TestSerializerConfiguration.class})`, ou via `@Bean new FactoryUtil()`
  (`FactoryUtilTestConfig` da A2). Não usam a auto-config da A1 nem resetam o estado estático do `FactoryUtil`.
- Não usados pelos irmãos: `ReflectionComparator`, `DynamicAccessorUtil`, `PropertyCopier`, a parte de
  getters/setters/métodos do `ReflectionUtil`, `FactoryUtil.getBeanFromName/getBeanOptional`, a
  `ApiException` desta lib (A2 e A3 têm `ApiException` própria em pacote próprio).

**Acoplamentos que importam**
- Comunicação só por chamadas estáticas e pelo `ApplicationContext` estático do `FactoryUtil`. Nenhuma ordem de
  auto-configuração entre A1 e A2: a A2 só consulta o `FactoryUtil` depois do refresh (no `ApplicationRunner`), quando o
  `ApplicationContextAware` já rodou. Em aplicação real (B/C), o `FactoryUtil` vem da auto-config da A1.
- Contrato mínimo exigido pelos irmãos: FQN e assinaturas dos membros acima; `FactoryUtil` concreto, público, com
  construtor público sem argumentos, registrável sem a auto-config; `getBean` falhando com a `ApiException` da A1.
- Fora da A1, para as etapas seguintes: a A2 usa APIs de Jackson 2/Boot 3 (`Jackson2ObjectMapperBuilderCustomizer`,
  `Jackson2ObjectMapperBuilder`, `com.fasterxml.jackson.databind.*`) e `org.springframework.lang.Nullable`, e publica
  `application.yml` no jar com `spring.main.allow-bean-definition-overriding: true`. Nada disso é responsabilidade da A1.

## Integrações externas
Nenhuma em runtime. No pipeline: SonarCloud (organização `gregory-feijon-libs`, projectKey
`gregory-feijon-libs_object-factory-commons-spring-lib`), Semgrep, OWASP Dependency-Check, Maven Central (Sonatype).

## Convenções do projeto
- Utilitários estáticos, `final`, construtor privado via Lombok; logging via `@Slf4j`.
- Validação de argumentos lança `ApiException` (não `IllegalArgumentException`).
- Padrão Strategy em cadeia de fallback: `FieldUtil` (setter/getter → VarHandle via `MethodHandles.privateLookupIn` →
  `FieldUtils.write/readField(..., forceAccess=true)`) e `DynamicAccessorUtil` (lista `SetterConversionStrategy`).
- Caches de reflection em `ConcurrentHashMap` (`ReflectionUtil`: GETTER/SETTER/ALL_METHODS; `ReflectionTypeUtil`:
  SIMPLE_TYPE/WRAPPER/ARRAY_PRIMITIVE_OR_WRAPPER).
- Listas retornadas por `ReflectionUtil` são mutáveis de propósito.
- Javadoc em inglês e completo em toda API pública; `@SuppressWarnings("java:Sxxxx")` pontuais para Sonar.
- Evitar `synchronized` (justificativa: virtual threads) — usar atômicos.
- Mensagens de commit no formato `[UPDATE] ...`.

## Testes
- ~250 métodos `@Test`/`@ParameterizedTest` em 8 classes; com expansão de parametrizados ≈ 308 execuções (todas verdes
  na última medição registrada). Classes: `FactoryUtilTest` (32), `ReflectionTypeUtilTest` (50),
  `ReflectionComparatorTest` (35), `ReflectionUtilTest` (34), `DynamicAccessorUtilTest` (32), `EnumUtilTest` (28),
  `FieldUtilTest` (27), `PropertyCopierTest` (12).
- Frameworks: JUnit 5 (Jupiter + params), AssertJ, Mockito (via `spring-boot-starter-test`).
- Estilo: `@Nested` + `@DisplayName` em tudo, Given/When/Then, AssertJ (`assertThat`, `assertThatThrownBy`).
- Spring: só `FactoryUtilTest` sobe contexto — `@SpringBootTest` + `@Import(FactoryUtilTestConfig.class)`.
  `TestApplication` (`@SpringBootApplication`) fica no pacote raiz de teste. `FactoryUtilTestConfig`
  (`@TestConfiguration`) declara `@Bean factoryUtil`, `testService`, `anotherTestService`.
  O teste lê/escreve o `AtomicReference` estático do `FactoryUtil` via `Field.setAccessible(true)` para salvar e
  restaurar o contexto entre testes, e usa `Mockito.mock(ApplicationContext)` (`MockFactory`) para o caminho de erro.
- Fixtures reutilizáveis: `domain/**` (POJOs Lombok, records, enums, genéricos/wildcards), `service/**`,
  `utils/TestObjectFactory`, `MockFactory`, `ParameterizedTestSources`, `CustomAssertions`, `TestUtil`.
- Sem `src/test/resources`.
- Cobertura: JaCoCo XML em `target/site/jacoco/jacoco.xml` consumido pelo Sonar. Exclusões:
  Sonar `**/config/**, **/exception/**, **/package-info.java`; JaCoCo `**/config/**, **/exception/**`.
  Gaps conhecidos e aceitos: caminhos em que todas as estratégias de `FieldUtil` falham; catches de
  `InvocationTargetException/IllegalAccessException` em `DynamicAccessorUtil`; ramos inalcançáveis em
  `ReflectionComparator`; 1 branch em `EnumUtil.isMatchingEnum`.

## Configuração e deploy
- Fluxo de branches: branch de trabalho → PR para `develop` → branch `release/X.Y.Z` (ou `hotfix/X.Y.Z`) criada
  manualmente no GitHub dispara a publicação.
- `.github/workflows/ci-develop.yaml` (push/PR em `develop`): JDK **21** Temurin; `mvn -B clean verify sonar:sonar`
  (`SONAR_TOKEN`); Semgrep com `.semgrep.yaml`; OWASP `dependency-check-maven:check` com `-DfailBuildOnCVSS=7`
  (`NVD_API_KEY`); upload do relatório.
- `.github/workflows/deploy-release.yaml` (push em `release/**`, `hotfix/**`):
  1. `validate`: valida nome da branch e formato semver; **exige versão do pom == versão do nome da branch**;
     JDK 21; `mvn -B clean verify`; em hotfix roda também Sonar, Semgrep e OWASP.
  2. `deploy`: importa chave GPG (`GPG_PRIVATE_KEY`), JDK 21, `mvn clean deploy -P release --settings
     .github/maven-settings.xml -DskipTests` (`MAVEN_GPG_KEYNAME`, `MAVEN_GPG_PASSPHRASE`, `OSSRH_USERNAME`,
     `OSSRH_PASSWORD` → `SONATYPE_USERNAME/PASSWORD`); cria GitHub Release com tag `vX.Y.Z`.
  3. `merge-and-cleanup`: com `BYPASS_TOKEN`, merge `--no-ff` da release em `main`, depois `main` em `develop`, e
     **apaga todas as outras branches `release/*` (ou `hotfix/*`) remotas**.
- `.github/maven-settings.xml`: server `central` com credenciais por env; perfil `signing` ativo com `gpg.keyname`/
  `gpg.passphrase` por env.
- `.github/dependabot.yaml`: Maven semanal, até 5 PRs, **ignora majors de `org.springframework*`**.
- Actions fixadas por SHA (checkout v6.0.2, setup-java v5.2.0, cache v5.0.3, upload-artifact v4.6.2,
  action-gh-release v2.5.0).

## Armadilhas e conhecimento não óbvio
- **Versões Spring desacopladas**: `spring-context` é fixado à parte (6.2.19) do Boot (3.5.16). Ao trocar a linha do
  Boot é preciso trocar os dois juntos (ou passar a importar o BOM `spring-boot-dependencies`), senão o classpath mistura
  Framework de gerações diferentes.
- **Java 21 em quatro lugares**: `java.version` no pom e `java-version: '21'` em três `setup-java` (ci-develop,
  deploy-release validate e deploy). Mudar só o pom quebra o pipeline.
- **Pipeline de release só conhece uma linha**: `merge-and-cleanup` faz merge em `main`/`develop` e apaga as outras
  `release/*`. Uma release de manutenção 3.x (ex.: `release/3.0.1` saindo de `maintenance/3.x`) seria mergeada em
  `main`/`develop` (já na 4.x) e apagaria branches de release da outra linha. Precisa de ajuste antes de publicar
  versões das duas linhas em paralelo.
- Dependabot ignora majors do Spring: o salto para Boot 4 / Framework 7 é manual; e na `maintenance/3.x` o Dependabot
  (que roda só na branch padrão) não atualizará nada.
- `FactoryUtil` aparece duas vezes nos testes: como `@Component` (scan da auto-config e do `@SpringBootApplication` de
  teste) e como `@Bean factoryUtil` em `FactoryUtilTestConfig`. Funciona porque o Spring permite que um `@Bean` substitua
  um bean de component scan com o mesmo nome; vale reverificar se a regra de override mudar numa versão nova do Framework.
- `FactoryUtil` guarda o contexto em campo estático e o primeiro vence: em testes com vários contextos (cache do
  Spring Test) o contexto pode ser de outro teste; por isso o teste salva/restaura via reflection.
- Javadoc da auto-config indica o FQN errado para `spring.autoconfigure.exclude`
  (`io.github.gregoryfeijon.object.factory.config...`, falta `.commons`). O correto é
  `io.github.gregoryfeijon.object.factory.commons.config.ObjectFactoryCommonsAutoConfiguration`.
- `FieldUtil` cai em `FieldUtils.*Field(..., true)` (deep reflection com `setAccessible`) quando getter/setter e
  VarHandle falham (ex.: campo `final`, onde o VarHandle é somente leitura). Mudanças da JDK que restringem a escrita
  reflexiva em campos `final` (JEP 500, aviso a partir da JDK 26) afetam esse caminho, e quem o usa de verdade é a
  cópia profunda da A3 (`ObjectFactoryUtil.copyField`).
- `mvn test` sem `clean` após renomear ou remover classes de teste aninhadas deixa `.class` antigos em
  `target/test-classes` e o Surefire roda "testes fantasma". Sempre `clean`.
- Não há README no repositório (só `HELP.md` gerado pelo Initializr, ignorado no `.gitignore`). `.claude/` também está
  no `.gitignore`.
- O nome do artefato, `groupId`, SCM e developers no pom são exigidos pelo Central; não remover.

## Decisões registradas
- 2026-07 — `ReflectionUtil` dividido em `ReflectionUtil`, `ReflectionComparator`, `DynamicAccessorUtil`,
  `PropertyCopier` e `ReflectionValidationUtil` (package-private) — SRP; breaking change aceito porque só projetos
  próprios consomem a lib (entrou na 3.0.0).
- 2026-12 — 3.0.0: atualização de dependências e correção de CVE via import do `log4j-bom` 2.26.1.
- 2026-12-22 — 4.0.0 terá Java 25 + Spring Boot 4.2.1, desenvolvida em `chore/upgrade-java-and-spring-version`
  (fluxo: branch → `develop` → release manual). A linha 3.x segue em `maintenance/3.x`, que recebe README e descrição
  do pom com tabela de compatibilidade.
