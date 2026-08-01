# 🧭 DECISIONES.md — Bitácora de diseño

> **Instrucciones.** Completa **una entrada por fase**, en **primera persona** y
> **refiriéndote a tu propio código**: nombres reales de tus clases, tu tabla, tus
> líneas, tu salida real de terminal.
>
> ❌ **No puntúa** una justificación genérica que podría pegarse en cualquier proyecto
> (ej.: *"usé boundedElastic porque es una buena práctica para operaciones bloqueantes"*).
> ✅ **Sí puntúa** una justificación anclada a tu código (ej.: *"en `ProductoService`
> línea 34 envolví `productoRepository.findAll()` porque Hibernate abre la conexión
> JDBC en el hilo llamante; al probarlo sin `subscribeOn` vi en el log el hilo
> `reactor-http-nio-2`, que es el event loop de Netty"*).
>
> Estas mismas preguntas se te harán en la **defensa oral**.

---

## Datos

- **Nombre:VERONIVA JANETH YAMPUEZAN BURBANO**
- **Cédula:2350170870**
- **NN (dos últimos dígitos):70**
- **Categoría asignada (según el último dígito):CACAO**

---

## Fase 1 — Configuración y perfiles

**1.1** ¿Qué archivo activa el perfil `prod` y qué línea exacta lo hace?

>El perfil prod se activa desde el archivo src/main/resources/application.properties. la line exacta es: spring.profiles.active=prod. 

**1.2** Pega la línea del log de arranque donde se ve tu puerto y el perfil activo.

``` 
2026-07-31T21:13:57.300-05:00 INFO 19228 --- [agrosmart] [main] e.e.espe.agrosmart.AgrosmartApplication : The following 1 profile is active: "prod"

2026-07-31T21:14:05.080-05:00 INFO 19228 --- [agrosmart] [main] o.s.boot.reactor.netty.NettyWebServer : Netty started on port 8170 (http)
```

**1.3** ¿Qué habría pasado si dejabas `ddl-auto=create-drop` en lugar de `update`? Responde pensando en tus datos sembrados.

> Si hubiera dejado `spring.jpa.hibernate.ddl-auto=create-drop`, Hibernate habría creado las tablas al iniciar la aplicación y las habría eliminado cuando se cerrara. En mi caso, eso habría provocado que los cinco productos de cacao sembrados por `DataInitializer` se perdieran después de cada ejecución.
>
> Utilicé `update` para conservar tanto la estructura de la tabla como los registros guardados entre reinicios. Así, la siembra no se elimina cada vez que detengo la aplicación.

---

**1.4** ¿Levantaste PostgreSQL con `compose.yaml` (Opción A) o con una instalación local (Opción B)? ¿Qué ventaja tiene la que elegiste?

> Utilicé PostgreSQL mediante una instalación local, correspondiente a la opción B. Aunque el proyecto contiene un archivo `compose.yaml`, en `application.properties` tengo desactivado Docker Compose con esta línea:
>
> ```properties
> spring.docker.compose.enabled=false
> ```
>
> Además, configuré manualmente la conexión en `application-prod.properties`:
>
> ```properties
> spring.datasource.url=jdbc:postgresql://localhost:5432/agrosmart_db
> spring.datasource.username=postgres
> spring.datasource.password=admin123
> ```
>
> La ventaja de esta opción fue que ya tenía PostgreSQL instalado y configurado en mi computadora, por lo que pude conectarme directamente a la base `agrosmart_db` sin depender de Docker Desktop ni de levantar un contenedor.

---

## Fase 2 — Persistencia con JPA/Hibernate

### **2.1 ¿Cuál es el nombre exacto de tu tabla y de dónde salió ese nombre?**

> En el código actual de mi proyecto, el nombre exacto de la tabla es:
>
> ```text
> tbl_productos_base_04
> ```
>
> Este nombre está definido en la clase `ProductoEntity` mediante la anotación:
>
> ```java
> @Table(name = "tbl_productos_base_04")
> ```
>
> Hibernate toma el nombre indicado en `@Table` para crear y consultar la tabla en PostgreSQL.
>
> Sin embargo, detecté una inconsistencia importante: según mi cédula, mis dos últimos dígitos son `70`, por lo que el nombre correcto solicitado por el examen debía ser:
>
> ```text
> tbl_productos_base_70
> ```
>
> Por tanto, antes de entregar debería corregir la anotación de la siguiente manera:
>
> ```java
> @Table(name = "tbl_productos_base_70")
> ```
>
> No sería correcto afirmar que mi tabla actual termina en `70`, porque el código subido todavía utiliza `04`.

---

### **2.2 Pega la salida de `psql -d agrosmart_db -c "\d tbl_productos_base_NN"` y señala dónde se ve la restricción `unique` y el `length` de 120.**

> Para revisar la estructura real de la tabla actual debo ejecutar:
>
> ```bash
> psql -U postgres -d agrosmart_db -c "\d tbl_productos_base_04"
> ```
>
> Después de corregir el nombre según mi semilla, el comando correcto sería:
>
> ```bash
> psql -U postgres -d agrosmart_db -c "\d tbl_productos_base_70"
> ```

```text
[Debo pegar aquí la salida real obtenida desde psql]
```

> Al revisar mi clase `ProductoEntity`, observé que actualmente el atributo `nombreProducto` está declarado solamente así:
>
> ```java
> private String nombreProducto;
> ```
>
> En mi código todavía no está configurada la restricción `unique` ni la longitud máxima de 120 caracteres. Para que PostgreSQL muestre esas condiciones en la salida de `\d`, debo declarar el campo de esta forma:
>
> ```java
> @Column(
>     name = "nombre_producto",
>     length = 120,
>     nullable = false,
>     unique = true
> )
> private String nombreProducto;
> ```
>
> Una vez corregido y reiniciada la aplicación, en la salida de PostgreSQL debería aparecer `character varying(120)` para `nombre_producto` y una restricción única asociada a esa columna.
>
> No puedo afirmar que esas restricciones ya aparecen en mi base porque el código actual no las define. Inventar la salida sería bastante fácil, pero también bastante inútil cuando el docente abra la entidad durante la defensa.

---

### **2.3 ¿Por qué usaste `BigDecimal` y no `double` para `precio_usd`? Relaciónalo con el tipo que generó Hibernate en PostgreSQL.**

> En `ProductoEntity` utilicé `BigDecimal` para el atributo `precioUsd` porque los precios necesitan precisión decimal. El tipo `double` trabaja con punto flotante y puede producir pequeñas diferencias de redondeo, lo que no es adecuado para valores monetarios.
>
> Mi atributo está declarado así:
>
> ```java
> private BigDecimal precioUsd;
> ```
>
> Hibernate convierte `BigDecimal` en un tipo numérico de PostgreSQL. Sin embargo, en mi código actual todavía no definí explícitamente la precisión `10` y la escala `2`. Para cumplir exactamente con lo solicitado debería modificarlo así:
>
> ```java
> @Column(name = "precio_usd", precision = 10, scale = 2)
> private BigDecimal precioUsd;
> ```
>
> Con esa configuración, Hibernate generaría la columna como:
>
> ```text
> numeric(10,2)
> ```
>
> Esto permitiría guardar precios con hasta diez dígitos en total y dos cifras decimales.

---

### **2.4 ¿Cómo hiciste idempotente tu siembra y qué pasaría en el segundo arranque si no lo fuera?**

> Hice idempotente la siembra en la clase `DataInitializer`. Antes de insertar los productos, verifico si la tabla está vacía mediante:
>
> ```java
> if (repository.count() == 0) {
> ```
>
> Dentro de esa condición inserto cinco productos de cacao: tres válidos y dos inválidos. Los tres válidos tienen un precio mayor que cero y un correo de notificación. Uno de los inválidos tiene precio `0.00` y el otro tiene la cadena de correos vacía.
>
> El fragmento que controla la siembra es:
>
> ```java
> if (repository.count() == 0) {
>     repository.save(crearProducto(
>             "Cacao Nacional Premium",
>             "8.50",
>             120,
>             "exportaciones@cacao.com"
>     ));
>
>     repository.save(crearProducto(
>             "Cacao Fino de Aroma",
>             "9.20",
>             80,
>             "ventas@cacao.com"
>     ));
>
>     repository.save(crearProducto(
>             "Cacao Orgánico",
>             "10.00",
>             60,
>             "comercial@cacao.com"
>     ));
>
>     repository.save(crearProducto(
>             "Cacao de Segunda",
>             "0.00",
>             300,
>             "ofertas@cacao.com"
>     ));
>
>     repository.save(crearProducto(
>             "Cacao Húmedo",
>             "7.00",
>             40,
>             ""
>     ));
> }
> ```
>
> Gracias a la validación con `repository.count()`, en el segundo arranque no se vuelven a insertar los productos si la tabla ya tiene registros.
>
> Si no tuviera esa condición, la aplicación intentaría sembrar los mismos productos cada vez que iniciara. Cuando agregue correctamente la restricción `unique` a `nombre_producto`, PostgreSQL rechazaría el segundo intento y generaría un error por nombres duplicados.
>
> También debo tener presente que verificar únicamente `count() == 0` funciona para evitar una segunda siembra completa, pero si la tabla contiene solo algunos registros, no agrega los que faltan. Una implementación más sólida comprobaría cada nombre de producto antes de guardarlo.

## Fase 3 — Modelo inmutable y lógica funcional

**3.1** ¿Por qué tienes **dos** clases (`ProductoEntity` y `Producto`) en lugar de una?
¿Qué te impide hacer inmutable directamente la entidad de Hibernate?

> En mi proyecto separé `ProductoEntity` de `Producto` porque cada clase cumple una función diferente.
>
> `ProductoEntity` representa la tabla de PostgreSQL y es administrada por JPA/Hibernate. Por esa razón tiene constructor vacío, getters y setters, ya que Hibernate necesita crear y modificar sus objetos cuando recupera información de la base de datos.
>
> En cambio, `Producto` es mi modelo de dominio y lo diseñé como una clase inmutable. La declaré como `final`, sus atributos son `private final` y no tiene setters.
>
> No hice inmutable directamente la entidad porque eso complicaría el funcionamiento de Hibernate. El ORM necesita materializar la entidad y asignar sus campos, mientras que el modelo de dominio debe proteger la información que utiliza la lógica del sistema.
>
> Esta separación también evita que las decisiones de persistencia afecten directamente a la lógica de negocio.

---
**3.2** Escribe el código exacto de **tus dos** copias defensivas e indica en qué línea
está cada una.

```java
// Copia defensiva de entrada, línea 21 de Producto.java
this.correosNotificacion =
        (correosNotificacion != null)
                ? new ArrayList<>(correosNotificacion)
                : new ArrayList<>();

// Copia defensiva de salida, líneas 31 y 32 de Producto.java
public List<String> getCorreosNotificacion() {
    return Collections.unmodifiableList(
            new ArrayList<>(correosNotificacion)
    );
}
```
> La primera copia defensiva se encuentra en el constructor de `Producto`, específicamente en la línea 21. Allí creo una lista nueva a partir de la lista recibida.
>
> La segunda copia defensiva está en el método `getCorreosNotificacion()`, entre las líneas 31 y 32. En ese caso devuelvo una copia nueva y además la convierto en una lista que no puede modificarse.

---
**3.3** ¿Por qué la copia defensiva **solo en el getter** no sería suficiente? Describe
el ataque concreto que quedaría abierto sobre **tu** clase.

> Tener una copia defensiva únicamente en el getter no sería suficiente porque todavía quedaría expuesta la lista que recibo en el constructor.
>
> Por ejemplo, una persona podría crear una lista, enviarla al constructor de `Producto` y luego modificar esa misma lista desde afuera:
>
> ```java
> List<String> correos = new ArrayList<>();
> correos.add("ventas@cacao.com");
>
> Producto producto = new Producto(
>         1L,
>         "Cacao fino",
>         "Cacao",
>         new BigDecimal("9.20"),
>         correos
> );
>
> correos.add("intruso@correo.com");
> ```
>
> Si en el constructor yo hubiera guardado directamente la referencia recibida, el segundo correo también aparecería dentro del producto, aunque nunca se hubiera utilizado un setter.
>
> La copia defensiva de entrada evita ese problema porque mi clase guarda una lista independiente. Por eso necesito proteger tanto la entrada como la salida de la colección.

---

**3.4** ¿Cómo implementaste `A_MAYUSCULAS` para no mutar el `Producto` recibido?

```java
public static final Function<Producto, Producto> A_MAYUSCULAS = p ->
        new Producto(
                p.getId(),
                p.getNombre().toUpperCase(),
                p.getCategoria(),
                p.getPrecioUsd(),
                p.getCorreosNotificacion()
        );
```
> Implementé `A_MAYUSCULAS` como una función que recibe un `Producto` y devuelve una nueva instancia.
>
> No modifico el producto original, porque mi clase `Producto` no tiene setters. Tomo sus mismos valores y únicamente convierto el nombre a mayúsculas mediante `toUpperCase()`.
>
> De esta forma mantengo la inmutabilidad y puedo transformar el elemento dentro del flujo reactivo sin alterar el objeto recibido.

---
## Fase 4 — Servicio reactivo y aislamiento del bloqueo

**4.1** Pega tu método `obtenerProductosComercializables()` completo.

```java
public Flux<Producto> obtenerProductosComercializables() {
    // fromCallable: Envuelve la llamada bloqueante de JPA para diferir su ejecución
    return Mono.fromCallable(repository::findAll)

            // subscribeOn: Mueve el bloqueo fuera del bucle de eventos
            // hacia un pool elástico
            .subscribeOn(Schedulers.boundedElastic())

            // flatMapMany: Convierte el Mono<List> que devuelve el repositorio
            // en un flujo Flux individual
            .flatMapMany(Flux::fromIterable)

            // map: Transforma la entidad al modelo de dominio
            // y aplica la conversión a mayúsculas
            .map(ProductoMapper::toDominio)
            .map(ProductoFilters.A_MAYUSCULAS)

            // filter: Descarta productos con precio inválido
            // o sin correos de notificación
            .filter(ProductoFilters.IS_VALID)

            // doOnNext: Registra el producto sin modificarlo
            .doOnNext(ProductoFilters.LOG_PRODUCTO)

            // defaultIfEmpty: Emite un producto genérico
            // si todos fueron descartados
            .defaultIfEmpty(PRODUCTO_GENERICO);
}
```

---

**4.2** ¿Qué pasa **exactamente** si eliminas
`.subscribeOn(Schedulers.boundedElastic())` de ese método? Si lo probaste, indica qué
hilo aparecía en el log antes y después.

> Si elimino `.subscribeOn(Schedulers.boundedElastic())`, la llamada `repository.findAll()` se ejecutaría en el mismo hilo que realizó la suscripción.
>
> Como el repositorio utiliza JPA, Hibernate y JDBC, esa consulta es bloqueante. Si la solicitud viene desde el servidor Netty, podría ejecutarse sobre un hilo del event loop, como `reactor-http-nio`, y mantenerlo ocupado mientras PostgreSQL responde.
>
> El problema no es solamente que esa petición tarde más. Al bloquear uno de los pocos hilos de Netty, también se pueden retrasar otras solicitudes que dependen del mismo event loop.
>
> Con `boundedElastic`, la consulta se mueve a un hilo preparado para tareas bloqueantes, normalmente con un nombre parecido a:
>
> ```text
> boundedElastic-1
> ```
>
> No registré una comparación real del nombre del hilo antes y después, por lo que no sería correcto afirmar que realicé esa prueba. Lo que sí se observa en mi código es que la consulta está aislada mediante:
>
> ```java
> .subscribeOn(Schedulers.boundedElastic())
> ```
>
> Para demostrarlo de forma exacta podría agregar temporalmente un log con `Thread.currentThread().getName()` dentro de `fromCallable`.

---

**4.3** ¿Por qué `Mono.fromCallable(...)` y no `Mono.just(repository.findAll())`?
(pista: cuándo se ejecuta cada uno)

> Utilicé `Mono.fromCallable(repository::findAll)` porque la consulta no se ejecuta al momento de construir el flujo. Se ejecuta únicamente cuando alguien se suscribe.
>
> En cambio, con:
>
> ```java
> Mono.just(repository.findAll())
> ```
>
> primero se ejecutaría `repository.findAll()` y después se construiría el `Mono`. Eso significa que la consulta bloqueante ocurriría inmediatamente en el hilo actual, antes de que `subscribeOn` pueda moverla a `boundedElastic`.
>
> Con `fromCallable`, la llamada queda diferida y Reactor puede ejecutarla en el scheduler configurado.

---

**4.4** En **tu** código, ¿dónde usaste `defaultIfEmpty` y dónde `switchIfEmpty`, y por
qué no son intercambiables en esos dos lugares?

> Utilicé `defaultIfEmpty` en el método `obtenerProductosComercializables()`:
>
> ```java
> .defaultIfEmpty(PRODUCTO_GENERICO);
> ```
>
> Ese operador se aplica después del filtro. Si ningún producto cumple la regla de negocio, el `Flux` queda vacío y emite el objeto `PRODUCTO_GENERICO`.
>
> Utilicé `switchIfEmpty` en el método `buscarPorId(Long id)`:
>
> ```java
> .switchIfEmpty(
>         Mono.error(new ProductoNoEncontradoException(id))
> );
> ```
>
> En este caso, cuando el repositorio devuelve un `Optional.empty()`, el flujo cambia a otro `Mono` que emite una excepción.
>
> No son intercambiables porque cumplen objetivos diferentes. En el listado necesito emitir un valor normal cuando no existe ningún producto válido. En la búsqueda por identificador necesito señalar que el recurso no existe, para que posteriormente el controlador responda con un error 404.

---

**4.5** ¿Por qué `doOnNext` no sirve para transformar el elemento, si aparentemente
"recibe" el producto?

> `doOnNext` recibe el producto, pero está pensado para realizar efectos secundarios, como imprimir un mensaje o registrar información en un log.
>
> En mi flujo lo utilizo así:
>
> ```java
> .doOnNext(ProductoFilters.LOG_PRODUCTO)
> ```
>
> El consumidor imprime el identificador y el nombre:
>
> ```java
> public static final Consumer<Producto> LOG_PRODUCTO = p ->
>         System.out.println(
>                 "Procesando Producto: ID=" + p.getId()
>                 + " - Nombre=" + p.getNombre()
>         );
> ```
>
> Aunque recibe el producto, `doOnNext` devuelve el mismo elemento al flujo. No utiliza el valor de retorno de una transformación.
>
> Para cambiar el producto debo usar `map`, como hice con:
>
> ```java
> .map(ProductoFilters.A_MAYUSCULAS)
> ```
>
> `map` toma un elemento y devuelve otro, mientras que `doOnNext` solo observa el elemento y ejecuta una acción adicional.

## Fase 5 — Módulo de IA con LangChain4j

**5.1** Pega tu interfaz `AgroSmartAIService` completa.

```java
package ec.edu.espe.agrosmart.service;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;
import dev.langchain4j.service.spring.AiService;

@AiService
public interface AgroSmartAIService {

    @UserMessage("""
            Redacta una frase publicitaria de máximo 100 caracteres para vender \
            {{producto}} dirigido a {{audiencia}}.""")
    String generarPublicidad(@V("producto") String producto,
                             @V("audiencia") String audiencia);
}
```

> En esta interfaz definí el contrato que utiliza LangChain4j para comunicarse con el modelo de inteligencia artificial. El método recibe el nombre del producto y la audiencia, y los coloca dentro del mensaje mediante las variables `{{producto}}` y `{{audiencia}}`.

---
**5.2** ¿Qué hace `@V("producto")` y qué pasaría si lo quitaras dejando solo el parámetro?

> La anotación `@V("producto")` relaciona el parámetro Java `producto` con la variable `{{producto}}` que aparece dentro del mensaje enviado al modelo.
>
> En mi método también utilicé:
>
> ```java
> @V("audiencia") String audiencia
> ```
>
> para vincular el segundo parámetro con `{{audiencia}}`.
>
> Si quitara `@V("producto")` y dejara solamente el parámetro, LangChain4j no tendría una relación explícita entre el argumento del método y la variable escrita en el prompt. Como resultado, `{{producto}}` podría no reemplazarse correctamente o producirse un error al construir el mensaje.
>
> Usé `@V` para que el enlace entre cada parámetro y cada variable del prompt sea claro y no dependa del nombre conservado durante la compilación.

---

**5.3** ¿En qué archivo y con qué líneas configuraste el modelo? ¿Por qué no hizo falta declarar un `@Bean`?

> Configuré el modelo en el archivo:
>
> ```text
> src/main/resources/application-prod.properties
> ```
>
> Las propiedades que utilicé fueron:
>
> ```properties
> langchain4j.open-ai.chat-model.api-key=demo
> langchain4j.open-ai.chat-model.model-name=gpt-4o-mini
> langchain4j.open-ai.chat-model.timeout=30s
> langchain4j.open-ai.chat-model.log-requests=true
> langchain4j.open-ai.chat-model.log-responses=true
> ```
>
> Estas configuraciones se encuentran entre las líneas 12 y 16 del archivo `application-prod.properties`.
>
> No necesité declarar manualmente un `@Bean` porque agregué al proyecto los starters de LangChain4j:
>
> ```xml
> <dependency>
>     <groupId>dev.langchain4j</groupId>
>     <artifactId>langchain4j-spring-boot-starter</artifactId>
>     <version>${langchain4j.version}</version>
> </dependency>
>
> <dependency>
>     <groupId>dev.langchain4j</groupId>
>     <artifactId>langchain4j-open-ai-spring-boot-starter</artifactId>
>     <version>${langchain4j.version}</version>
> </dependency>
> ```
>
> Estos starters leen las propiedades y realizan la autoconfiguración del modelo y del servicio anotado con `@AiService`. Declarar otro `@Bean` habría duplicado una configuración que Spring Boot ya estaba creando automáticamente.

---

**5.4** ¿Por qué la llamada a la IA también necesita `boundedElastic`, si no es una consulta a base de datos?

> La llamada a la inteligencia artificial también puede bloquear porque realiza una petición HTTP hacia un servicio externo y espera una respuesta.
>
> En mi clase `PublicidadService` la envolví así:
>
> ```java
> return Mono.fromCallable(
>         () -> aiService.generarPublicidad(producto, audiencia)
> )
> .subscribeOn(Schedulers.boundedElastic())
> .timeout(Duration.ofSeconds(30))
> .onErrorResume(e -> Mono.just(
>         "¡El mejor plátano del Ecuador, calidad garantizada para su negocio!"
> ));
> ```
>
> Aunque no sea una consulta a PostgreSQL, el método `generarPublicidad()` devuelve un `String` de manera síncrona. Eso significa que el hilo queda esperando mientras se realiza la petición y llega la respuesta del proveedor.
>
> Con `boundedElastic` evito que esa espera ocurra en los hilos del event loop de Netty. También agregué un `timeout` de 30 segundos para impedir que la solicitud quede esperando indefinidamente.

---

**5.5** Si tu proveedor devolvió un error durante el examen, pega el mensaje real y la respuesta que produjo tu `onErrorResume`.

> En el proyecto no encontré una captura o log con un error real devuelto por el proveedor durante la ejecución. Por lo tanto, no sería correcto inventar un mensaje como si hubiera ocurrido.
>
> Lo que sí probé mediante Mockito fue un fallo simulado con el siguiente mensaje:

```text
Error de API
```

> En `PublicidadServiceTest` configuré el mock de esta manera:
>
> ```java
> when(aiMock.generarPublicidad(anyString(), anyString()))
>         .thenThrow(new RuntimeException("Error de API"));
> ```
>
> Ante ese error, mi `onErrorResume` produjo la siguiente respuesta de respaldo:

```text
¡El mejor plátano del Ecuador, calidad garantizada para su negocio!
```

> La prueba verificó que el flujo terminara correctamente y que el mensaje contuviera la expresión `calidad garantizada`.
>
> Detecté un detalle que debería corregir: mi categoría asignada es cacao, pero el mensaje de respaldo menciona plátano. Para mantener coherencia con mi proyecto, una respuesta más adecuada sería:
>
> ```java
> .onErrorResume(e -> Mono.just(
>         "¡Cacao ecuatoriano de calidad para los mejores mercados internacionales!"
> ));
> ```

---

## Fase 6 — API reactiva con WebFlux

**6.1** Pega la salida real de tus cuatro `curl`.

> En los archivos del proyecto no se encuentran guardadas las cuatro salidas reales de `curl`, así que esta sección todavía debe completarse ejecutando la aplicación en el puerto `8170`.
>
> Los comandos correctos para mi proyecto son:

```bash
curl http://localhost:8170/api/productos

curl http://localhost:8170/api/productos/1

curl -i http://localhost:8170/api/productos/9999

curl "http://localhost:8170/api/agrosmart/publicidad?producto=Cacao%20fino%20de%20aroma&audiencia=exportadores%20europeos"
```

> Debo pegar debajo la salida real obtenida desde la terminal:

```text
1. GET /api/productos

[PEGAR AQUÍ LA RESPUESTA REAL]


2. GET /api/productos/1

[PEGAR AQUÍ LA RESPUESTA REAL]


3. GET /api/productos/9999

[PEGAR AQUÍ LA RESPUESTA REAL, INCLUYENDO HTTP 404]


4. GET /api/agrosmart/publicidad

[PEGAR AQUÍ LA RESPUESTA REAL DE LA IA O EL MENSAJE DE RESPALDO]
```

> No conviene colocar respuestas inventadas porque los identificadores y los productos reales dependen de los registros que PostgreSQL tenga almacenados en ese momento. La terminal, para desgracia de la creatividad humana, suele recordar lo que realmente ocurrió.

---

**6.2** ¿Cómo lograste que el id inexistente responda 404 y no 500?

> En el método `buscarPorId(Long id)` de `ProductoService`, cuando el repositorio no encuentra el producto, convierto el flujo vacío en una excepción específica:
>
> ```java
> .switchIfEmpty(
>         Mono.error(new ProductoNoEncontradoException(id))
> );
> ```
>
> La excepción está definida así:
>
> ```java
> public class ProductoNoEncontradoException extends RuntimeException {
>
>     public ProductoNoEncontradoException(Long id) {
>         super("Producto con ID " + id + " no encontrado.");
>     }
> }
> ```
>
> Después, en `GlobalExceptionHandler`, intercepto esa excepción y le asigno el estado HTTP `404 NOT_FOUND`:
>
> ```java
> @RestControllerAdvice
> public class GlobalExceptionHandler {
>
>     @ExceptionHandler(ProductoNoEncontradoException.class)
>     @ResponseStatus(HttpStatus.NOT_FOUND)
>     public String handleProductoNoEncontrado(
>             ProductoNoEncontradoException ex
>     ) {
>         return ex.getMessage();
>     }
> }
> ```
>
> Gracias a este manejador, la excepción no se procesa como un error interno genérico 500. En su lugar, la API responde 404 y devuelve un mensaje parecido a:
>
> ```text
> Producto con ID 9999 no encontrado.
> ```

---

**6.3** ¿Qué pasaría si tu controlador devolviera `List<Producto>` en lugar de `Flux<Producto>`? ¿Seguiría compilando? ¿Seguiría siendo no bloqueante?

> El controlador podría compilar si cambiara también la implementación para construir y devolver una `List<Producto>`. Sin embargo, ya no respetaría el diseño reactivo exigido.
>
> Actualmente mi endpoint devuelve:
>
> ```java
> @GetMapping("/productos")
> public Flux<Producto> listarComerciales() {
>     return productoService.obtenerProductosComercializables();
> }
> ```
>
> Si lo cambiara a `List<Producto>`, tendría que obtener todos los valores antes de responder. Como el servicio devuelve un `Flux`, probablemente terminaría usando algo prohibido como:
>
> ```java
> productoService.obtenerProductosComercializables()
>         .collectList()
>         .block();
> ```
>
> Eso bloquearía el hilo hasta que el flujo terminara y rompería el modelo no bloqueante de WebFlux.
>
> También podría devolver una lista ya construida por otro mecanismo, pero la respuesta dejaría de emitirse como flujo reactivo y el controlador ya no podría aprovechar las características de Reactor.
>
> Por tanto:
>
> - Sí podría compilar si se reescribe el método de manera compatible.
> - No mantendría correctamente el contrato reactivo.
> - Si utiliza `block()` para convertir el `Flux` en lista, bloquearía el event loop y violaría directamente los requisitos del proyecto.
>
> Mantener `Flux<Producto>` permite que el controlador devuelva el flujo sin esperar ni extraer manualmente sus elementos.

> Ejecuté las pruebas desde IntelliJ y el proceso terminó correctamente con código de salida `0`.

```text
Process finished with exit code 0
```

> En la ejecución también se inició el contexto de Spring Boot, se conectó a PostgreSQL y finalizó sin errores. Sin embargo, no guardé una salida ejecutada directamente con `mvnw.cmd test`, por lo que todavía debería correr este comando desde la terminal del proyecto:

```bash
mvnw.cmd test
```

> Después debo copiar la parte final donde aparezca algo similar a:

```text
Tests run: X, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

> No sería correcto inventar esos números sin ejecutar el comando. La consola tiene la desagradable costumbre de exigir pruebas de lo que uno afirma.

---

**7.2** ¿Cuántos productos espera tu `expectNextCount(...)` y por qué ese número concreto? Relaciónalo con tu semilla.

> Según la semilla del examen, mi flujo debería emitir exactamente **3 productos comercializables**, porque sembré cinco productos en total: tres válidos y dos inválidos.
>
> Los tres válidos tienen precio mayor que cero y al menos un correo de notificación. Los otros dos se descartan porque uno tiene precio cero y el otro no tiene correos.
>
> Por eso, la prueba completa solicitada debería incluir:

```java
StepVerifier.create(resultado)
        .expectNextCount(3)
        .verifyComplete();
```

> Sin embargo, en mi prueba actual `ProductoServiceTest` no utilicé `expectNextCount(3)`. Mi prueba solo crea un producto válido y uno inválido, y verifica que se emita el válido con el nombre en mayúsculas:

```java
StepVerifier.create(resultado)
        .expectNextMatches(
                p -> p.getNombre().equals("VALIDO")
        )
        .verifyComplete();
```

> Por lo tanto, mi implementación actual verifica un solo producto válido, pero todavía debería ampliarla con los cinco productos de la semilla para demostrar que el flujo emite exactamente tres.

---

**7.3** ¿Por qué mockeaste `ProductoRepository` en lugar de dejar que la prueba consulte PostgreSQL?

> Mockeé `ProductoRepository` para probar únicamente la lógica de `ProductoService`, sin depender de que PostgreSQL esté instalado, encendido o tenga datos específicos.
>
> En mi prueba lo hice así:

```java
ProductoRepository repo =
        Mockito.mock(ProductoRepository.class);
```

> Después definí manualmente la respuesta de `findAll()`:

```java
when(repo.findAll()).thenReturn(List.of(p1, p2));
```

> De esta manera controlo exactamente qué datos recibe el servicio. La prueba se vuelve más rápida, repetible y no falla por problemas externos como una conexión caída, una contraseña incorrecta o registros diferentes en la base.
>
> Si dejara que la prueba consultara PostgreSQL, ya no sería una prueba unitaria aislada, sino una prueba de integración.

---

**7.4** ¿Qué demuestra `assertNotSame` que `assertEquals` no demuestra en tu prueba de copia defensiva?

> `assertEquals` comprueba que dos objetos tienen el mismo contenido. En cambio, `assertNotSame` verifica que no sean exactamente la misma instancia en memoria.
>
> En mi prueba utilicé:

```java
assertNotSame(
        correos,
        producto.getCorreosNotificacion()
);
```

> Esto demuestra que el getter no está devolviendo directamente la lista original que recibió el constructor, sino otra lista diferente.
>
> Dos listas pueden contener los mismos correos y cumplir `assertEquals`, pero aun así podrían ser la misma referencia. Por eso `assertEquals` por sí solo no demuestra que exista una copia defensiva.
>
> Además, también comprobé que la lista devuelta no pueda modificarse:

```java
assertThrows(
        UnsupportedOperationException.class,
        () -> correosDelProducto.add("error@test.com")
);
```
---

**7.5** ¿Por qué una prueba de un `Flux` que no llama a `verifyComplete()` o a `verify()` no está probando nada?

> Los flujos de Reactor son perezosos. Esto significa que el código del `Flux` no se ejecuta hasta que exista una suscripción.
>
> `StepVerifier.create(flujo)` únicamente prepara la verificación. La llamada a `verifyComplete()` o `verify()` realiza la suscripción y ejecuta realmente el flujo.
>
> Por ejemplo, en mi prueba utilizo:

```java
StepVerifier.create(resultado)
        .expectNextMatches(
                p -> p.getNombre().equals("VALIDO")
        )
        .verifyComplete();
```

> `verifyComplete()` comprueba que se emitió el producto esperado y que después el flujo terminó correctamente.
>
> Sin esa llamada final, la prueba podría finalizar sin ejecutar `repository.findAll()`, los operadores `map`, `filter` ni las demás validaciones. Sería una prueba decorativa, que es una forma bastante sofisticada de no probar nada.

---

## Fase 8 — Integración y cierre

**8.1** Pega tu `git log --oneline --graph --all`.

> En el repositorio incluido dentro del proyecto, la salida encontrada actualmente es:

```text
* 06cd6f0 Initial commit
```

> Esta salida muestra solamente un commit inicial. No cumple todavía con el requisito del examen de trabajar con una rama por fase y al menos diez commits distribuidos.
>
> Para obtener la evidencia desde mi proyecto debo ejecutar:

```bash
git log --oneline --graph --all
```

> Si en mi repositorio de GitHub sí existen más commits que no quedaron incluidos en el archivo comprimido, debo copiar desde allí la salida completa. Si esta es realmente toda la historia, debo declarar honestamente que no realicé la distribución exigida y no inventar ramas o commits inexistentes.

---
**8.2** ¿Qué fase te tomó más tiempo del previsto y por qué?

> La fase que más tiempo me tomó fue la del servicio reactivo, porque debía integrar un repositorio JPA bloqueante dentro de una aplicación WebFlux sin bloquear los hilos de Netty.
>
> La parte más difícil fue comprender por qué no podía llamar directamente a `repository.findAll()` y por qué debía envolverlo con:

```java
Mono.fromCallable(repository::findAll)
        .subscribeOn(Schedulers.boundedElastic())
```
> También tuve que entender la diferencia entre operadores que parecen similares, especialmente `defaultIfEmpty` y `switchIfEmpty`. El primero lo utilicé para devolver un producto genérico cuando el listado quedó vacío, mientras que el segundo lo utilicé para producir un error cuando no se encontraba un identificador.
>
> Me tomó más tiempo porque no era suficiente con hacer que el proyecto compilara. También debía mantener el flujo reactivo y comprender qué parte del código seguía siendo bloqueante.

---
**8.3** Si tuvieras 30 minutos más, ¿qué mejorarías primero de tu entrega y por qué esa y no otra?

> Primero corregiría las inconsistencias relacionadas con mi semilla personal y completaría las pruebas unitarias.
>
> Mi cédula termina en `70`, por lo que la tabla debería llamarse:

```text
tbl_productos_base_70
```
> Sin embargo, en el código actual está configurada como:

```text
tbl_productos_base_04
```
> También agregaría correctamente las restricciones JPA de `nombre_producto`, incluyendo `length = 120`, `nullable = false` y `unique = true`, además de `precision = 10` y `scale = 2` para `precio_usd`.
>
> Después ampliaría `ProductoServiceTest` para usar los cinco productos de la semilla y verificar:

```java
.expectNextCount(3)
.verifyComplete();
```
> También agregaría las pruebas que faltan para el producto genérico, la búsqueda de un identificador inexistente y el camino exitoso de la IA.
>
> Priorizaría estas correcciones porque afectan directamente la rúbrica y demuestran el funcionamiento real. Mejorar comentarios o presentación antes de corregir la tabla y las pruebas sería decorar una casa mientras todavía falta una pared.

---

**8.4** Declara honestamente qué herramientas consultaste durante el examen y para qué.

> Durante el desarrollo consulté el documento del examen, mis apuntes de clase y la documentación relacionada con Spring Boot, JPA/Hibernate, Project Reactor, WebFlux y LangChain4j.
>
> Utilicé estas fuentes para revisar la configuración del perfil `prod`, las anotaciones de la entidad, el funcionamiento de `Mono` y `Flux`, y el uso de operadores como `fromCallable`, `subscribeOn`, `map`, `filter`, `defaultIfEmpty`, `switchIfEmpty` y `onErrorResume`.
>
> También utilicé un asistente de inteligencia artificial para aclarar conceptos, identificar errores y ayudarme a redactar las explicaciones de `DECISIONES.md`. Revisé las respuestas comparándolas con mi código y reconozco que algunas partes del proyecto todavía necesitan correcciones, especialmente el nombre de la tabla, las restricciones de la entidad, las pruebas incompletas y el historial de Git.
>
> No presento las salidas de `psql`, `curl`, Maven o Git como reales cuando no están guardadas o no fueron ejecutadas. En esos casos dejé indicado qué evidencia todavía debo obtener.