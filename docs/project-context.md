# Contexto do projeto object-factory-commons-spring-lib

> Mantido pelo agente requirements-planner. Última atualização: 2026-12-29 (tarefa fieldutil-field-hiding).

## Propósito
Biblioteca Java publicada no Maven Central como `io.github.gregoryfeijon:object-factory-commons-spring-lib`
(licença MIT). Reúne utilitários genéricos de reflection, enum, acesso a campos e lookup estático de beans Spring. Não
tem estado de negócio, não expõe endpoints nem acessa I/O.

Consumidores: somente projetos próprios do autor (por isso breaking changes de API são aceitáveis e já foram feitos,
ex.: split do `ReflectionUtil` na 3.0.0). Consumidores diretos conhecidos: `serializer-provider-spring-lib` (A2) e
`object-factory-util-spring-lib` (A3); ver "Ecossistema".

### Linhas de versão
| Versão da lib | Java | Spring Boot | Spring Framework | Branch base | Situação |
|---|---|---|---|---|---|
| 4.x | 25+ | 4.x (build com 4.2.1) | 7.x (7.1.1) | `develop` -> `main` | ativa |
| 3.x | 21+ | 3.5.x (3.5.16) | 6.2.x | `maintenance/3.x` | manutenção (correções e CVEs) |

Mesmo groupId/artifactId e mesmos pacotes Java nas duas linhas; a API pública é idêntica (comparada por
`javap -protected -s` entre 3.0.0 e 4.0.0). A tabela também está no `README.md` das duas linhas.
Este documento descreve a **linha 4.x** (estado da `chore/upgrade-java-and-spring-version` / `develop`); diferenças da
3.x estão em "Linha 3.x".

## Stack (linha 4.x, versão 4.0.0)
- Java 25: só `maven.compiler.release=${java.version}` (25). Não há mais `source`/`target`.
- **Sem parent POM; BOM importado**: `org.springframework.boot:spring-boot-dependencies` `${spring-boot.version}` =
  **4.2.1** em `dependencyManagement` (import, não parent, para não herdar config de plugin de aplicação). Única
  versão fixada à mão: `commons-lang3` `${commons-lang3.version}` = **3.22.0** (o BOM 4.2.1 traz 3.21.0; decisão do
  autor em 2026-12-29), declarada no `dependencyManagement` **antes** do import do BOM, já que a primeira declaração
  vence. Sobrescrever a propriedade do Boot não funciona com BOM importado. Ao subir o `spring-boot.version`, conferir se
  o BOM já alcançou ou passou essa versão e, se sim, remover o override. Resolve Spring Framework 7.1.1, log4j2 2.26.1 (por isso o `log4j-bom` saiu),
  Lombok 1.18.48.
- Dependências: `spring-context`, `org.jspecify:jspecify` (declarada de propósito: o código importa
  `org.jspecify.annotations.NonNull`), `spring-boot-autoconfigure`, `lombok` (`provided`+`optional`), `slf4j-api`
  (`provided`), `commons-lang3` (única dependência de runtime não-Spring), `spring-boot-starter-test` (`test`).
- **Não há `spring-boot-autoconfigure-processor`**: saiu na 4.0.0. Ele nunca rodou (com `annotationProcessorPaths`
  configurado o javac não procura processadores no classpath) e o jar nunca teve `spring-autoconfigure-metadata.properties`,
  nem na 3.0.0. Ligá-lo mudaria o conteúdo do jar; foi decidido não ligar.
- Plugins (versão explícita):
  - `maven-enforcer-plugin` 3.7.0, `validate`: `requireJavaVersion [25,)` e `bannedDependencies` (`searchTransitive`)
    contra `org.springframework.boot:*:(,4.0.0)`, `org.springframework:*:(,7.0.0)` e
    `com.fasterxml.jackson.core:jackson-databind`. Qualquer comando Maven com JDK < 25 falha de propósito.
  - `maven-compiler-plugin` 3.16.0 com `annotationProcessorPathsUseDepMgmt=true` (Lombok do processor sem versão, segue o
    BOM — evita desalinhar Lombok da API e do processor quando o BOM sobe); `showDeprecation=true` via propriedade.
  - `maven-dependency-plugin` 3.11.0, goal `properties` (expõe `${org.mockito:mockito-core:jar}`).
  - `maven-surefire-plugin` 3.5.6 com `<argLine>@{argLine} -javaagent:${org.mockito:mockito-core:jar}</argLine>`; a
    propriedade `<argLine></argLine>` vazia é o fallback quando o JaCoCo não roda (sem ela a JVM de teste recebe o
    literal `@{argLine}`).
  - `jacoco-maven-plugin` 0.8.16, `central-publishing-maven-plugin` 0.12.0, `maven-source-plugin` 3.4.0,
    `maven-javadoc-plugin` 3.12.0 (`failOnError=false`, mantido de propósito), `sonar-maven-plugin` 5.9.0.7382.
- Perfil `release`: `maven-gpg-plugin` 3.2.8 (`sign` em `verify`, `--batch --pinentry-mode loopback`).
- Maven Wrapper 3.3.4, Maven 3.10.2 (desde 2026-12-29; roda bem no JDK 25).
- Rodar local (o `JAVA_HOME` global da máquina do autor é o JDK 21; não alterar PATH/`JAVA_HOME` global, definir por
  comando):
  - Git Bash, 4.x: `JAVA_HOME="C:/Program Files/Java/jdk-25.0.5.1" ./mvnw clean verify`
  - PowerShell, 4.x: `$env:JAVA_HOME='C:\Program Files\Java\jdk-25.0.5.1'; .\mvnw.cmd clean verify`
  - 3.x: o mesmo com `C:/Program Files/Java/jdk-21`. A variável de usuário `JAVA_HOME_25` existe, mas sessões antigas
    podem não enxergá-la.
  Sempre usar `clean` (ver Armadilhas).

## Arquitetura
Pacote raiz `io.github.gregoryfeijon.object.factory.commons` (todos os pacotes têm `package-info.java` com javadoc; sem
`@NullMarked`):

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
  Erros viram `ApiException`; variantes `Optional` nunca lançam. `setApplicationContext` tem o parâmetro anotado com
  `org.jspecify.annotations.NonNull` (na 3.x, `org.springframework.lang.NonNull`); sem efeito binário.
- `ReflectionUtil`, `ReflectionComparator`, `DynamicAccessorUtil`, `PropertyCopier`, `ReflectionTypeUtil`,
  `FieldUtil`, `EnumUtil` — ver árvore acima.
- `ApiException`.
- **Não existe** `@ObjectConstructor` nem outra anotação pública aqui: ela mora na A3
  (`io.github.gregoryfeijon.object.factory.util.domain.annotation`).

## Auto-configuração
- `ObjectFactoryCommonsAutoConfiguration`: `@AutoConfiguration` (`org.springframework.boot.autoconfigure`, mesmo pacote
  no Boot 4) + `@ComponentScan(basePackages = "io.github.gregoryfeijon.object.factory.commons")`. Na prática só registra
  `FactoryUtil`. O `@ComponentScan` foi mantido de propósito: trocar por `@Import(FactoryUtil.class)` mudaria o que entra
  no contexto do consumidor.
- Registro: `src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`
  (uma linha, FQN da classe). Sem `spring.factories`. Descoberta confirmada no Boot 4.2.1 por teste
  (`ImportCandidates.load`).
- Para desligar: `spring.autoconfigure.exclude=io.github.gregoryfeijon.object.factory.commons.config.ObjectFactoryCommonsAutoConfiguration`
  (o javadoc da classe tinha o FQN errado, sem `.commons`; corrigido nas duas linhas).
- Classes Spring no código principal: Boot só `AutoConfiguration`; Framework `ComponentScan`, `ApplicationContext`,
  `ApplicationContextAware`, `BeansException`, `Component`, `CollectionUtils`, `StringUtils`, `ObjectUtils`,
  `ReflectionUtils.getAllDeclaredMethods`. Nenhum `org.springframework.lang.*` no código da 4.x.
- commons-lang3: `ClassUtils` (ReflectionTypeUtil, DynamicAccessorUtil), `reflect.FieldUtils` (FieldUtil).

## Jackson
Nenhum uso de Jackson no código ou nos testes e nenhuma dependência Jackson declarada. Na 4.x o enforcer proíbe
`com.fasterxml.jackson.core:jackson-databind` (Jackson 2) inclusive transitivo. `com.fasterxml.jackson.core:jackson-annotations`
pode aparecer como transitiva do Jackson 3 (groupId antigo por desenho) e não viola a regra. A configuração de Jackson da
família já mora na A2 (`JacksonCustomizationAutoConfiguration`) e não usa nada desta lib.

## Ecossistema / libs relacionadas
Cada lib da cadeia é tratada isoladamente: os módulos menores existem para serem reaproveitados em outros projetos além
do principal. O "projeto principal", no sentido do autor, é a A3 (`object-factory-util-spring-lib`), que compila o que as
três libs fazem; esta lib é um módulo dela. Upgrades de versão se fazem lib a lib, mantendo a usabilidade para quem
depende de cada uma.

Cadeia de consumo (sempre por versões publicadas no Central, sem SNAPSHOT):
`object-factory-commons-spring-lib` (A1, esta) -> `serializer-provider-spring-lib` (A2) ->
`object-factory-util-spring-lib` (A3) -> `twil-cdr-lib-domain` 3.x (B) -> `twil-cdr-back-adapter` 2.0.0 (C).
Repositórios irmãos: `D:\Projetos\Java\pessoais\libs\spring\{serializer-provider,object-factory-util}-spring-lib`.
Levantamento de 2026-12-22, nas branches `release/3.0.0` das duas (ainda Java 21 / Boot 3.5.16, dependendo da A1 3.0.0).

**Papéis**
- **A1**: utilitários de reflection/tipos/enum/campos e lookup estático de beans (`FactoryUtil`).
- **A2 `serializer-provider-spring-lib`**: serialização Gson/Jackson trocável em runtime (`SerializerProvider`,
  `SerializerAdapter`, `GsonAdapter`, `JacksonAdapter`), customização de Jackson (`JacksonCustomizationAutoConfiguration`),
  clone binário com allowlist (`SerializationUtil`, `SafeObjectInputStream`). Inicializa o `SerializerProvider` num
  `ApplicationRunner`.
- **A3 `object-factory-util-spring-lib`**: cópia profunda de objetos/coleções (`ObjectFactoryUtil` + `internal/**`),
  anotações `@ObjectConstructor`, `@ObjectCopyExclude`, `@ObjectCopyExclusions`, `@FieldCopyName`. Sem auto-config.

**O que A2/A3 usam desta lib** (contrato fixado pelos testes de caracterização e de consumidor):
- A2 main: `FactoryUtil.getBeansOfType` e `getBean`; `EnumUtil.getEnumOrNull(Class, Function, Object)`;
  `ReflectionTypeUtil.isSimpleType` em `SafeObjectInputStream` — **é a allowlist de segurança da desserialização
  binária**: mudar `getWrapperTypes()`/`isSimpleType` muda o que a A2 aceita.
- A3 main: `FieldUtil.setProtectedFieldValue`/`getProtectedFieldValue` (cópia campo a campo; a A3 filtra só
  `static final`, então escreve em `final` de instância pelo caminho de deep reflection);
  `ReflectionUtil.getFieldsAsCollection(Object, Supplier)` (a **ordem** — classe concreta primeiro, depois superclasses —
  sustenta o mapeamento com field hiding); `ReflectionTypeUtil.getRawType`, `isClassMapCollection`, `isCollection`,
  `isPrimitiveOrEnum`, `isWrapperType`, `isSimpleType`, `defaultValueFor`.
- Testes de A2/A3: registram `FactoryUtil` à mão (`@SpringBootTest(classes = {FactoryUtil.class, ...})` ou
  `@Bean new FactoryUtil()`), sem a auto-config da A1 e sem resetar o estado estático.
- Não usados pelos irmãos: `ReflectionComparator`, `DynamicAccessorUtil`, `PropertyCopier`, a parte de
  getters/setters/métodos do `ReflectionUtil`, `getBeanFromName/getBeanOptional`, a `ApiException` desta lib.

**Acoplamentos que importam**
- Comunicação só por chamadas estáticas e pelo `ApplicationContext` estático do `FactoryUtil`. Nenhuma ordem de
  auto-configuração entre A1 e A2 (a A2 consulta o `FactoryUtil` depois do refresh).
- Contrato mínimo: FQN e assinaturas dos membros acima; `FactoryUtil` público, concreto, com construtor público sem
  argumentos, registrável sem a auto-config; `getBean` falhando com a `ApiException` da A1.
- Para as etapas A2/A3 (fora desta lib): a A2 usa APIs Jackson 2/Boot 3 (`Jackson2ObjectMapperBuilderCustomizer`,
  `Jackson2ObjectMapperBuilder`, `com.fasterxml.jackson.databind.*`) e `org.springframework.lang.Nullable`, e publica
  `application.yml` no jar com `spring.main.allow-bean-definition-overriding: true`.

## Integrações externas
Nenhuma em runtime. No pipeline: SonarCloud (organização `gregory-feijon-libs`, projectKey
`gregory-feijon-libs_object-factory-commons-spring-lib`), Semgrep, OWASP Dependency-Check, Maven Central (Sonatype).

## Convenções do projeto
- Utilitários estáticos, `final`, construtor privado via Lombok; logging via `@Slf4j`.
- Validação de argumentos lança `ApiException` (não `IllegalArgumentException`).
- Strategy em cadeia de fallback: `FieldUtil` e `DynamicAccessorUtil` (lista `SetterConversionStrategy`). No
  `FieldUtil`, as listas diretas `DIRECT_SETTER_STRATEGIES`/`DIRECT_GETTER_STRATEGIES` (VarHandle via
  `MethodHandles.privateLookupIn(field.getDeclaringClass(), ...)` -> `FieldUtils.writeField/readField(field, ...,
  forceAccess=true)`) são declaradas explicitamente; as completas (`SETTER_STRATEGIES`/`GETTER_STRATEGIES`) são montadas
  por `withAccessorFirst(acessor, diretas)`, com o setter/getter por nome primeiro. A lista direta é usada quando o nome
  do campo se repete na hierarquia do alvo (ver Armadilhas). Não reordenar nem inserir estratégias antes do acessor sem
  rever as duas listas.
- Caches de reflection em `ConcurrentHashMap`. Listas retornadas por `ReflectionUtil` são mutáveis de propósito.
- Javadoc em inglês e completo em toda API pública; `@SuppressWarnings("java:Sxxxx")` pontuais para Sonar.
- Evitar `synchronized` (virtual threads) — usar atômicos.
- Nulidade: anotações JSpecify pontuais, sem `@NullMarked`.
- Commits no formato `[UPDATE] ...`.
- Workflows e dependabot: o arquivo é **idêntico entre as linhas, exceto o bloco `env`** (ver Configuração e deploy).

## Testes
- Linha 4.x: **469 execuções**, todas verdes no JDK 25. Linha 3.x: **330**, verdes no JDK 21. A contagem vale pelo
  console do Maven: na 4.x a soma dos XMLs do Surefire dá um número menor e errado.
- `FieldUtilFieldHidingRegressionTest` (`...commons`): teste da correção de field hiding, **autocontido** (domínio em
  classes aninhadas, Java puro, sem Lombok/Spring/Mockito/`TestUtil`) e **idêntico byte a byte nas duas linhas** —
  manter assim ao editar. Grupos: `private`/`protected` ocultado, acessores nos dois níveis, acessor só no pai ou em
  ancestral, nome único com setter sobrescrito (acessor continua rodando), `final`, record/`static final`, `Field`
  alheio, e `StaticNameClashTests` (pai com `static` de mesmo nome que o campo de instância do filho: acessores
  pulados; o teste restaura o `static` no `@AfterEach`).
- Frameworks: JUnit 6 (Jupiter + params, via starter-test do Boot 4), AssertJ, Mockito (carregado como `-javaagent`, sem
  self-attach).
- Estilo: `@Nested` + `@DisplayName`, Given/When/Then, AssertJ.
- Classes originais: `FactoryUtilTest`, `ReflectionTypeUtilTest`, `ReflectionComparatorTest`, `ReflectionUtilTest`,
  `DynamicAccessorUtilTest`, `EnumUtilTest`, `FieldUtilTest`, `PropertyCopierTest`.
- Caracterização (fixadas primeiro na 3.0.0 / JDK 21, passam iguais na 4.x), em `...commons`:
  `FieldUtilCharacterizationTest` (campo `final` de instância, `static final`), `FieldUtilCopyCharacterizationTest`
  (cópia campo a campo como a A3 faz; as duas asserções do field hiding foram invertidas para o comportamento correto
  em 2026-12-29: `shouldCopyEveryHierarchySlot` e `shouldWriteDeclaringClassFieldWhenPrivateSuperclassFieldIsHidden`),
  `ReflectionUtilCharacterizationTest` (getters/setters/métodos em hierarquia e ordem de `getFieldsAsCollection` com
  campo ocultado), `ReflectionTypeUtilCharacterizationTest` e `ReflectionTypeUtilConsumerContractCharacterizationTest`
  (`getWrapperTypes`/`isSimpleType` = allowlist da A2 e demais métodos usados pela A3),
  `PropertyNameDerivationCharacterizationTest` (nomes de propriedade de borda). Domínio em
  `commons/domain/characterization/**`.
- Contexto Boot 4 e contrato dos consumidores, em `io.github.gregoryfeijon.object.factory.consumer` (fora do pacote da
  lib de propósito, para o scan da `@SpringBootApplication` de teste não pegar a lib):
  `ObjectFactoryCommonsAutoConfigurationTest` (`ApplicationContextRunner` + `AutoConfigurations.of`, `ImportCandidates`,
  `spring.autoconfigure.exclude`), `FactoryUtilStandaloneComponentTest` (`FactoryUtil` como classe de componente e como
  `@Bean new FactoryUtil()`, como A2/A3 fazem), `FactoryUtilSpringBootTestRegistrationTest`
  (`@SpringBootTest(classes = {FactoryUtil.class, ...})`). Apoio: `GreetingConfiguration`/`GreetingService` (sem
  estereótipo, de propósito, para não entrar no scan) e as extensões JUnit `FactoryUtilContextIsolation` (salva/zera/
  restaura o `AtomicReference` estático por método) e `FactoryUtilClassContextIsolation` (por classe, para
  `@SpringBootTest`).
- `FactoryUtilTest` continua com os próprios helpers de reflexão no `contextRef` (não migrado para a extensão para não
  sujar o diff de testes originais).
- Spring nos testes originais: `FactoryUtilTest` com `@SpringBootTest` + `@Import(FactoryUtilTestConfig.class)`;
  `TestApplication` no pacote raiz de teste.
- Fixtures: `domain/**`, `service/**`, `utils/TestObjectFactory`, `MockFactory`, `ParameterizedTestSources`,
  `CustomAssertions`, `TestUtil`. Sem `src/test/resources`.
- Cobertura (JaCoCo XML em `target/site/jacoco/jacoco.xml`, lido pelo Sonar), igual ou maior que a baseline 3.0.0;
  `FieldUtil` (igual nas duas linhas): LINE 61/62, BRANCH 18/18, METHOD 17/18 (a linha não coberta é a de
  `getValueUsingFieldUtils` quando todas as estratégias falham). Exclusões: Sonar `**/config/**, **/exception/**,
  **/package-info.java`; JaCoCo `**/config/**, **/exception/**`. Gaps aceitos: caminhos em que todas as estratégias do
  `FieldUtil` falham; catches de `InvocationTargetException/IllegalAccessException` em `DynamicAccessorUtil`; ramos
  inalcançáveis em `ReflectionComparator`; 1 branch em `EnumUtil.isMatchingEnum` e `ReflectionUtil`.

## Configuração e deploy
**Fluxo de branches (decisão do autor, 2026-12-22)**
- Linha 4.x: branch de trabalho -> PR para `develop` -> `release/X.Y.Z` criada manualmente no GitHub **só a partir da
  `develop`** -> publicação -> merge `--no-ff` da release em `main` -> merge `main` -> `develop` (sincronização por ORT).
- Linha 3.x: branch de trabalho -> PR para `maintenance/3.x` -> `release/3.Y.Z` criada da `maintenance/3.x` ->
  publicação -> merge só em `maintenance/3.x` (não toca `main`/`develop`).
- Não existe mais `hotfix/*`. Branch padrão do GitHub: `main`.

**Workflows** (o GitHub executa o YAML da ref que recebeu o push; cada linha tem sua cópia, idêntica exceto o `env`):
- `.github/workflows/ci-develop.yaml`: push/PR em `develop` e `maintenance/**`; `env.JAVA_VERSION` (25 na 4.x, 21 na
  3.x); `mvn -B clean verify sonar:sonar` com **análise secretless** (desde 2026-12-29:
  `SonarSource/sonarqube-auth-action` v1.2.0 troca o token OIDC do job por um token de análise de 30 min; job com
  `permissions: id-token: write, contents: read`; sem secret `SONAR_TOKEN` — o antigo expirou e o Sonar dava 403 desde
  nov/2026), Semgrep (`.semgrep.yaml`, regras SAST do código), OWASP `dependency-check-maven:check -DfailBuildOnCVSS=7
  -DsuppressionFile=dependency-check-suppressions.xml` (`NVD_API_KEY`), upload do relatório. O arquivo de supressões
  existe nas duas linhas: vazio na 4.x; na 3.x suprime as 12 CVEs do Spring Framework 6.2.x de 2026-08-20 (correção OSS
  só no 7.0.9; 6.2.20 é Enterprise Support Only), restritas a `org.springframework` 6.2.x e com justificativa. **É o único lugar com análise
  de segurança** (Sonar/Semgrep/OWASP saíram do deploy junto com o hotfix).
- `.github/workflows/deploy-release.yaml`: push em `release/**`. Bloco `env`:
  `JAVA_VERSION` / `LINE_MAJOR` / `LINE_BASE_BRANCH` / `MAKE_LATEST` = `25`/`4`/`develop`/`true` na 4.x e
  `21`/`3`/`maintenance/3.x`/`false` na 3.x.
  1. `validate`: nome `release/*`; **HEAD da release contido em `origin/$LINE_BASE_BRANCH`**
     (`git merge-base --is-ancestor HEAD origin/$LINE_BASE_BRANCH` — proíbe commit direto na release e release criada
     de outra base); semver; **major == `LINE_MAJOR`**; versão do pom == versão da branch; `mvn -B clean verify`.
  2. `deploy`: importa GPG (`GPG_PRIVATE_KEY`), `mvn clean deploy -P release --settings .github/maven-settings.xml
     -DskipTests` (`GPG_KEYNAME`, `GPG_PASSPHRASE`, `OSSRH_USERNAME`/`OSSRH_PASSWORD`); GitHub Release `vX.Y.Z` com
     `make_latest: ${{ env.MAKE_LATEST }}` (uma 3.x publicada depois não vira "latest").
  3. `merge-and-cleanup` (`BYPASS_TOKEN`): se `LINE_BASE_BRANCH == develop`, merge em `main` e `main` em `develop`;
     senão, merge só em `LINE_BASE_BRANCH`. Limpeza apaga só `release/${LINE_MAJOR}.*` diferentes da atual.
- `.github/maven-settings.xml`: server `central` com credenciais por env; perfil `signing` com `gpg.*` por env.
- Actions fixadas por SHA (checkout v6.0.2, setup-java v5.2.0, cache v5.0.3, upload-artifact v4.6.2,
  action-gh-release v2.5.0).

**Dependabot** (`.github/dependabot.yaml`): o GitHub só lê o arquivo da **branch padrão (`main`)**; por isso as duas
entradas moram lá (chegam via `develop` -> release -> `main`), e a cópia na `maintenance/3.x` é só referência.
- Entrada 4.x: `maven`, `target-branch: develop`, semanal, até 5 PRs, **sem** `ignore` (a 4.x fica sempre atualizada).
- Entrada 3.x: `target-branch: maintenance/3.x`, ignora `semver-major` de `org.springframework.boot:*` e
  `org.springframework:*`. Outros artefatos que passarem a exigir Java > 21 são barrados pelo CI (JDK 21 + enforcer da
  3.x) e viram `ignore` pontual quando aparecerem.
- Security updates do Dependabot não usam `target-branch`: só a branch padrão recebe.

## Linha 3.x (branch `maintenance/3.x`)
- Versão **3.0.1** (não publicada), Java 21 (`source/target/release` 21), sem BOM: `spring-context` 6.2.19 literal,
  Boot 3.5.16 por propriedade, `log4j-bom` 2.26.1 importado por CVE (GHSA-qv9r-c865-cp47), Surefire do super-POM, sem
  agente Mockito, `spring-boot-autoconfigure-processor` (morto) ainda declarado. 330 testes: os 308 originais + os 22
  do `FieldUtilFieldHidingRegressionTest`.
- A 3.0.1 traz só a correção de field hiding do `FieldUtil` (mesmo `FieldUtil.java` da 4.x, byte a byte) e o teste de
  regressão. O `README.md` das duas linhas tem uma seção `## Changelog` (4.x: entrada 4.0.0 com a correção e a
  referência à última 3.x = 3.0.1; 3.x: entrada 3.0.1 e exemplo Maven com `3.0.1`).
- Em relação à `release/3.0.0` (`e971ce7`), só ganhou: README com a tabela, `<description>` apontando a 4.x, javadoc do
  FQN corrigido, workflows/dependabot no desenho de duas linhas e `maven-enforcer-plugin` 3.7.0 com
  `enforceBytecodeVersion` (`maxJdkVersion` 21, regra embutida no enforcer, **sem** `extra-enforcer-rules`, que a
  deprecou) e `bannedDependencies` de `org.springframework.boot:*:[4.0.0,)` e `org.springframework:*:[7.0.0,)`.
- Regra da linha: só correções e CVEs; não levar JSpecify, versões novas de dependências nem testes novos da 4.x.
  Exceção: o teste de regressão de uma correção faz parte dela e vai junto (caso do `FieldUtilFieldHidingRegressionTest`;
  o `FieldUtilCopyCharacterizationTest` e o domínio `characterization` continuam só na 4.x).

## Armadilhas e conhecimento não óbvio
- **Comando Maven com o JDK errado**: o `JAVA_HOME` global da máquina do autor é o 21. Na 4.x o enforcer
  (`requireJavaVersion [25,)`) falha já no `validate` — é esperado; troque o JDK, não a regra.
- **`FieldUtil` e nome de campo repetido na hierarquia (desde 4.0.0 / 3.0.1)**: `set/getProtectedFieldValue` leem e
  gravam o `Field` exato, inclusive campo de superclasse ocultado. Quando o nome do campo aparece em mais de um campo da
  hierarquia do alvo (contando `static`, inclusive `serialVersionUID` declarado em vários níveis, e `protected`
  ocultado), os setters/getters são **pulados** e o acesso vai direto ao campo (VarHandle, depois `FieldUtils`): a regra
  de negócio do acessor não roda nesse caso. Motivo: o acessor é achado por nome e com despacho virtual, então gravaria
  ou leria o slot errado. Sem nome repetido, o acessor continua preferido (inclusive override com regra de negócio). Os
  nomes repetidos ficam num cache por classe (`ConcurrentHashMap`, `findRepeatedFieldNames` via
  `FieldUtils.getAllFieldsList`). Um `Field` de classe fora da hierarquia do alvo, sem acessor aplicável, agora falha com
  `ApiException` ("... after trying all strategies"); antes funcionava por coincidência de nome. Não há validação
  explícita disso (decisão).
- **JEP 500 (escrita reflexiva em `final`)**: passa a valer a partir do JDK 26 (aviso, depois bloqueio). O fallback de
  deep reflection do `FieldUtil` é o caminho usado pela cópia profunda da A3 (`ObjectFactoryUtil.copyField`) em campos
  `final` de instância. O JDK 25 ainda permite; a caracterização fixa o comportamento atual.
- **`@{argLine}` precisa de valor padrão**: sem a propriedade `<argLine></argLine>`, rodar só `surefire:test`,
  `-Djacoco.skip` ou IDE que importa o argLine sobe a JVM com o literal `@{argLine}` e quebra. Também: um argLine mal
  configurado zera a cobertura em silêncio — confira se o `jacoco.xml` foi gerado.
- **Lombok do processor**: não recolocar `<version>` no `annotationProcessorPaths`; ele vem do BOM
  (`annotationProcessorPathsUseDepMgmt`). Fixar à mão desalinha com o Lombok da API quando o BOM sobe.
- **Dois pipelines, um arquivo**: ao editar `ci-develop.yaml`/`deploy-release.yaml`/`dependabot.yaml` numa linha,
  replicar na outra mudando só o `env`. Mudança de Dependabot só tem efeito quando chega à `main`.
- **Release precisa estar contida na base**: commit direto na `release/*` (ou release criada de branch errada) falha no
  `validate`. Correções entram pela `develop` (ou `maintenance/3.x`) antes de criar a release.
- `FactoryUtil` aparece duas vezes nos testes originais: `@Component` (scan) e `@Bean factoryUtil` em
  `FactoryUtilTestConfig`. Funciona no Framework 7.1.1 (um `@Bean` substitui bean de scan com mesmo nome e classe). Não
  ligar `allow-bean-definition-overriding` para resolver problemas de teste.
- `FactoryUtil` guarda o contexto em campo estático e o primeiro vence: testes que sobem contexto devem usar
  `FactoryUtilContextIsolation`/`FactoryUtilClassContextIsolation` (ou salvar/restaurar como o `FactoryUtilTest`).
- Testes de contexto ficam no pacote `...object.factory.consumer`, fora do pacote da lib; não anotar
  `GreetingConfiguration` com estereótipo (entraria no scan e quebraria o teste de `exclude`).
- `mvn test` sem `clean` após renomear/remover classes de teste aninhadas deixa `.class` antigos em
  `target/test-classes` ("testes fantasma"). Sempre `clean`.
- `.claude/` está no `.gitignore`; `HELP.md` também. `README.md`, `docs/project-context.md` e `CLAUDE.md` são versionados.
- O nome do artefato, `groupId`, SCM e developers no pom são exigidos pelo Central; não remover.

## Decisões registradas
- 2026-07 — `ReflectionUtil` dividido em `ReflectionUtil`, `ReflectionComparator`, `DynamicAccessorUtil`,
  `PropertyCopier` e `ReflectionValidationUtil` (package-private) — SRP; breaking change aceito (entrou na 3.0.0).
- 2026-12 — 3.0.0: atualização de dependências e correção de CVE via import do `log4j-bom` 2.26.1.
- 2026-12-22 — 4.0.0 = Java 25 + Spring Boot 4.2.1 (Framework 7.1.1), mesma API da 3.0.0; 3.x segue em
  `maintenance/3.x` para Java 21 / Boot 3.5.x — duas linhas para quem ainda está em Java 21.
- 2026-12-22 — BOM do Boot por import (não parent) e sem versões à mão — o Dependabot sobe uma propriedade só.
- 2026-12-22 — Enforcer nas duas linhas (4.x: Java 25+, sem Boot 3/Spring 6/jackson-databind; 3.x: bytecode <= 21,
  sem Boot 4/Spring 7) — falha cedo e com mensagem clara em PRs do Dependabot ou JDK errado.
- 2026-12-22 — `spring-boot-autoconfigure-processor` removido em vez de ligado — nunca rodou; ligar mudaria o jar.
- 2026-12-22 — JSpecify pontual (`@NonNull` em `FactoryUtil`), sem `@NullMarked`; `@ComponentScan` e
  `javadoc failOnError=false` mantidos.
- 2026-12-22 — Pipeline: release só a partir da base da linha, mergeback release -> `main` -> `develop` (4.x) ou só na
  `maintenance/3.x`; `hotfix/*` removido; segurança (Sonar/Semgrep/OWASP) só no `ci-develop`.
- 2026-12-22 — Dependabot: entrada 4.x com `target-branch: develop` e sem trava; trava de majors Spring só na entrada 3.x.
- 2026-12-29 — Correção de field hiding no `FieldUtil`: lê e grava o `Field` exato (VarHandle com
  `privateLookupIn(field.getDeclaringClass())` e `FieldUtils.writeField(field, ...)`), e acessores pulados quando o nome
  se repete na hierarquia do alvo. Vale na 4.0.0 (sem bump) e na 3.0.1 — a A3 pareia os slots por classe declarante e
  espera que cada slot oculto mantenha o próprio estado. Breaking change aceito (só consumidores do autor).
- 2026-12-29 — Refatoração do `FieldUtil` (listas diretas explícitas + `withAccessorFirst`; varredura por
  `FieldUtils.getAllFieldsList`), sem mudança de comportamento. Mantido de propósito: campos `static` contam como nome
  repetido; o acessor é pulado para qualquer campo com nome repetido; a checagem fica no `FieldUtil`.
- 2026-12-29 — Exceção à regra "sem versões à mão": `commons-lang3` 3.22.0 sobrescreve o BOM, a pedido do autor (PR
  #35 do Dependabot), e o Maven do wrapper vai para 3.10.2 (PR #37). Os PRs #35, #36 e #37 eram contra a `develop`
  antiga; o #36 (sonar 5.9.0.7382) já estava atendido na 4.x.

## Pendências conhecidas
- No SonarCloud, confirmar que a análise de branches `maintenance/**` está habilitada/funciona.
- Workflows validados só por parser YAML; rodar `actionlint` quando disponível.
- A3 (`object-factory-util-spring-lib`): subir a dependência da A1 para a versão com a correção de field hiding (3.0.1
  na linha 3.x da A3, 4.0.0 na 4.x) e acrescentar ao `FieldHidingMappingTest` casos com campo pai `private` ocultado e
  com acessores Lombok (`@Getter @Setter`) nos dois níveis, esperando que cada slot mantenha o próprio estado. A suíte
  da A3 ainda não rodou contra a A1 corrigida.
- 4.0.0 e 3.0.1 desta lib ainda não publicadas (sem push).
