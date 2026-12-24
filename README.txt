# CuestionarioApp + Ochurus Framework

Sistema de cuestionarios multiplataforma construido sobre un framework propio de sockets TCP/TLS en Java (`Ochurus`), con persistencia en SQL Server, autenticación y roles, rate limiting, logging estructurado y un puente web HTTP/JSON mobile-first para jugar desde el celular sin modificar el núcleo del framework.

---

## Arquitectura

El proyecto está organizado en módulos desacoplados:

- **`Framework-Java` (`Ochurus`)**: framework genérico de sockets NDJSON con `ThreadPool`, soporte opcional de `SSLContext` / `ServerSocketFactory` (default TCP plano) y exposición de la IP remota en `Contexto` (`CLAVE_IP_CLIENTE`). No contiene lógica de negocio ni acceso a base de datos.
- **`CuestionarioApp`**: aplicación servidor que reutiliza los mismos controladores (`ControladorAuth`, `ControladorJuego`, `ControladorPreguntas`, `ControladorReportes`, `ControladorSistema`) para ambos canales:
  - **Puerto `8080` (TCP / TLS 1.3–1.2)**: protocolo NDJSON para clientes desktop.
  - **Puerto `8081` (HTTP/JSON)**: puente web embebido (`com.sun.net.httpserver.HttpServer` nativo de JDK 17) que sirve el frontend responsive desde `CuestionarioApp/frontend/`.
- **`aplicacionSockets` (C# / .NET)**: cliente desktop con soporte dual TCP plano / `SslStream` (TLS 1.2/1.3), badge `[TLS]`, botón **Health** y enmascaramiento de contraseñas en consola.
- **`App-Autos-Java`**: proyecto legado que comparte `Framework-Java`, mantenido 100% compatible.

```text
Cliente Desktop (C# / SslStream) ──[TCP/TLS :8080]──┐
                                                    ├──> CuestionarioApp (Controladores + Seguridad) ──> SQL Server
Navegador / Celular (HTML/JS)    ──[HTTP/JSON :8081]┘        │
                                                             └──> AppLogger (logs/ rotativo)


Resumen de etapas implementadasEtapaAlcanceEtapa 1Base de Ochurus + CuestionarioApp, protocolo JSON/NDJSON y flujo básico de cuestionario.Etapa 2Persistencia en SQL Server (SQLEXPRESS02), scripts idempotentes (01_schema_y_seed.sql) y verificación de esquema.Etapa 3Seguridad y usuarios (02_etapa3_usuarios.sql), PasswordHasher (PBKDF2WithHmacSHA256, 120k iteraciones, salt aleatorio), roles (ADMIN, JUGADOR, INVITADO), bootstrap de ADMIN y soporte en cliente C#.Etapa 4Transporte TLS 1.3/1.2 con KeyStore PKCS12, ControladorIntentosLogin (rate limiting con bloqueo temporal), timeout deslizante de sesión por inactividad, AppLogger estructurado e ISO-8601 (con sanitización de secretos), ConfiguracionServidor y sistema/health.Etapa 5Puente web HTTP/JSON nativo (ServidorWebHttp + GestorSesionesWeb en puerto 8081), headers defensivos, bloqueo de path traversal, sincronización por sesión contra doble-tap y frontend mobile-first en CuestionarioApp/frontend/.Suite de pruebas: 216/216 aserciones en verde (Etapa1Tests 45/45, Etapa2Tests 28/28, Etapa3Tests 56/56, Etapa4Tests 47/47, Etapa5Tests 40/40).RequisitosJDK 17 (javac / java y keytool)SQL Server Express (ej. instancia SQLEXPRESS02, puerto 1433, base cuestionario_app).NET SDK (para compilar/ejecutar aplicacionSockets)PowerShell 5.1+ (en Windows)ConfiguraciónEl servidor lee la configuración desde CuestionarioApp/config/server.properties y CuestionarioApp/config/db.properties, con precedencia de variables de entorno:Variables de entorno (CUESTIONARIO_*) > config/server.properties > Defaults segurosTomá como base CuestionarioApp/config/server.properties.example. Archivos sensibles excluidos en .gitignore:CuestionarioApp/config/server.propertiesCuestionarioApp/config/db.properties*.p12, *.jks, *.pfxlogs/Principales variables de entorno:VariableDescripciónDefaultCUESTIONARIO_TLS_ENABLEDActiva TLS 1.3/1.2 en puerto 8080falseCUESTIONARIO_TLS_KEYSTORE_PATHRuta al KeyStore PKCS12—CUESTIONARIO_TLS_KEYSTORE_PASSWORDContraseña del KeyStore—CUESTIONARIO_WEB_ENABLEDActiva el puente HTTP en puerto 8081trueCUESTIONARIO_WEB_HOSTInterfaz de escucha del puente HTTP0.0.0.0CUESTIONARIO_WEB_PORTPuerto del puente HTTP8081Cómo ejecutarlo1. Generar el certificado TLS de desarrollo (solo la primera vez)PowerShellpowershell -ExecutionPolicy Bypass -File "CuestionarioApp\scripts\generar_certificado_dev.ps1"
Genera CuestionarioApp\config\cuestionario-dev.p12 (ignorado por Git).2. Compilar y levantar el servidor (TCP/TLS :8080 + Web :8081)PowerShell$javac = 'C:\Program Files\jdk-17\bin\javac.exe'
$java  = 'C:\Program Files\jdk-17\bin\java.exe'
$cp    = 'Framework-Java\lib\gson-2.11.0.jar;CuestionarioApp\lib\mssql-jdbc-12.8.1.jre11.jar'

New-Item -ItemType Directory -Force -Path 'tmp\classes' | Out-Null
$srcs = (Get-ChildItem 'Framework-Java\src' -Recurse -Filter '*.java').FullName +
        (Get-ChildItem 'CuestionarioApp' -Recurse -Filter '*.java').FullName

& $javac -encoding UTF-8 -cp $cp -d 'tmp\classes' $srcs

$env:CUESTIONARIO_TLS_ENABLED           = 'true'
$env:CUESTIONARIO_TLS_KEYSTORE_PATH     = 'CuestionarioApp\config\cuestionario-dev.p12'
$env:CUESTIONARIO_TLS_KEYSTORE_PASSWORD = 'TU_CLAVE_KEYSTORE'

& $java "-Dfile.encoding=UTF-8" -cp "tmp\classes;$cp" Mains.Main
3. Conectar el cliente desktop C# (aplicacionSockets)En otra terminal PowerShell:PowerShelldotnet run --project "aplicacionSockets\aplicacionSockets\aplicacionSockets.csproj"
Marcá Usar TLS y Cert. dev (para aceptar el certificado autofirmado local), y usá el botón Health para verificar estado=UP | persistencia=SQLSERVER | bd=UP | tls=ENABLED.4. Abrir desde el navegador del celular (Wi-Fi local)Habilitá el puerto 8081 en el Firewall de Windows (una sola vez, como Administrador):PowerShellNew-NetFirewallRule -DisplayName "CuestionarioApp Web 8081" -Direction Inbound -Protocol TCP -LocalPort 8081 -Action Allow
Consultá tu IPv4 de Wi-Fi (Get-NetIPAddress -AddressFamily IPv4).Desde el celular conectado a la misma red, entrá a http://<TU_IP_LOCAL>:8081.5. Exponer por HTTPS desde internet (opcional)Para probar desde datos móviles sin abrir puertos en el router:PowerShellcloudflared tunnel --url http://localhost:8081
(Alternativa: ngrok http 8081.)Endpoints del Puente Web (:8081)MétodoRutaDescripciónGET/, /index.html, /styles.css, /app.jsFrontend mobile-first servido por lista blanca estricta.GET/api/healthDiagnóstico del sistema (200 OK si UP, 503 si DEGRADED).POST/api/comandoDespacha {"recurso","accion","parametros"} (máx. 16 KB) con Authorization: Bearer <token>.Observabilidad y logsLos logs estructurados se escriben en consola y en archivos rotativos dentro de logs/cuestionario-0.log con formato:Plaintext2026-12-21T20:09:47.003Z [INFO] [ControladorAuth.login] usuario=Alexby ip=127.0.0.1 | Login exitoso (rol=JUGADOR)
AppLogger sanitiza automáticamente contraseñas, tokens y hashes PBKDF2 antes de escribir.
Si querés guardarlo y subirlo al repo:

```powershell
git add README.md
git commit -m "Documentacion: README con arquitectura, etapas 1-5 y guia de ej