(() => {
    "use strict";

    const CATEGORIAS_CONOCIDAS = ["historia", "ciencia", "deporte", "geografia", "arte", "matematica"];
    const CATEGORIAS_META = {
        historia: { nombre: "Historia", desc: "Hechos, fechas y memoria cultural" },
        ciencia: { nombre: "Ciencia", desc: "Naturaleza, física y descubrimientos" },
        deporte: { nombre: "Deporte", desc: "Clubes, récords y competencias" },
        geografia: { nombre: "Geografía", desc: "Mapas, ciudades y paisajes" },
        arte: { nombre: "Arte", desc: "Música, cine, pintura y letras" },
        matematica: { nombre: "Matemática", desc: "Cálculo, lógica, geometría y números" }
    };
    const AVATARES_CATALOGO = [
        { clave: "clasico", nombre: "Clásico", bg: "#FFE6E2" },
        { clave: "mate", nombre: "Matero", bg: "#E2F4EA" },
        { clave: "pelota", nombre: "Futbolero", bg: "#FFF4D6" },
        { clave: "musica", nombre: "Melómano", bg: "#FFE6E2" },
        { clave: "lectura", nombre: "Lector", bg: "#DCE5FF" },
        { clave: "estrella", nombre: "Estrella", bg: "#FFF4D6" }
    ];
    const PATRON_USERNAME = /^[a-zA-Z0-9_.-]+$/;

    // Estado de sesion en memoria (+ sessionStorage solo para token/usuario/rol; NUNCA contrasenas)
    let sesion = cargarSesionGuardada();
    let ultimoUsuarioConocido = sesion ? sesion.usuario : "";
    let tabActiva = "inicio";

    // Estado de la partida en curso (Bloque 1: soporta estados B2 -> B3/B4 -> Continuar -> B6/B7)
    let partida = {
        activa: false,
        modo: "clasico",
        categoria: null,
        indiceActual: 1,
        totalPreguntas: 5,
        opcionesTexto: [],
        esperandoContinuar: false,
        siguientePaso: null, // { tipo: "pregunta", mensaje } | { tipo: "fin", mensaje }
        ultimaOpcionPendiente: null
    };

    const $ = (id) => document.getElementById(id);

    // Vistas principales
    const vistaLogin = $("vista-login");
    const vistaRegistro = $("vista-registro");
    const vistaSesionVencida = $("vista-sesion-vencida");
    const vistaElegirBarrio = $("vista-elegir-barrio");
    const vistaEditarPerfil = $("vista-editar-perfil");
    const vistaInsignias = $("vista-insignias");
    const vistaApp = $("vista-app");
    const vistaPartida = $("vista-partida");
    const vistaResultado = $("vista-resultado");
    const vistaResultadoPendiente = $("vista-resultado-pendiente");
    const modalAbandono = $("modal-abandono");

    // Selector de barrio (A5 / e6)
    const barrioBuscar = $("barrio-buscar");
    const btnBarrioLimpiarX = $("btn-barrio-limpiar-x");
    const barrioError = $("barrio-error");
    const barrioLista = $("barrio-lista");
    const barrioVacio = $("barrio-vacio");
    const btnBarrioLimpiar = $("btn-barrio-limpiar");
    const btnBarrioConfirmar = $("btn-barrio-confirmar");
    const btnBarrioSalir = $("btn-barrio-salir");

    let catalogoBarrios = [];
    let barrioSeleccionado = null;
    let contadorEscudoSvg = 0;

    // Auth (A1 / A2 / E9 / Invitado)
    const loginUsuario = $("login-usuario");
    const loginPassword = $("login-password");
    const loginUsuarioErr = $("login-usuario-err");
    const loginPasswordErr = $("login-password-err");
    const loginMensaje = $("login-mensaje");
    const btnLoginSubmit = $("btn-login-submit");

    const regUsuario = $("reg-usuario");
    const regPassword = $("reg-password");
    const regUsuarioErr = $("reg-usuario-err");
    const regPasswordErr = $("reg-password-err");
    const regMensaje = $("reg-mensaje");
    const btnRegSubmit = $("btn-reg-submit");
    const reqUserValid = $("req-user-valid");
    const reqPassLen = $("req-pass-len");

    const reloginUsuario = $("relogin-usuario");
    const reloginPassword = $("relogin-password");
    const reloginUsuarioErr = $("relogin-usuario-err");
    const reloginPasswordErr = $("relogin-password-err");
    const reloginMensaje = $("relogin-mensaje");
    const btnReloginSubmit = $("btn-relogin-submit");
    const e9Subtitulo = $("e9-subtitulo");

    const panelInvitado = $("panel-invitado");
    const authInvitado = $("auth-invitado");
    const invitadoErr = $("invitado-err");
    const btnInvitado = $("btn-invitado");
    const btnHealthAuth = $("btn-health-auth");

    // Inicio / Copa / Barrio / Perfil
    const homeError = $("home-error");
    const homeCategoriasGrid = $("home-categorias-grid");
    const homeAvatarSlot = $("home-avatar-slot");
    const homeSaludo = $("home-saludo");
    const homeRolPill = $("home-rol-pill");
    const homeEscudoSlot = $("home-escudo-slot");
    const homeBarrioTitulo = $("home-barrio-titulo");
    const homeSubPill = $("home-sub-pill");
    const homePartidasStat = $("home-partidas-stat");
    const homeInsigniasStat = $("home-insignias-stat");
    const homeBadgeChips = $("home-badge-chips");
    const homeCopaSub = $("home-copa-sub");

    const copaInvitadoAviso = $("copa-invitado-aviso");
    const copaContenido = $("copa-contenido");
    const copaTitulo = $("copa-titulo");
    const copaSemanaPill = $("copa-semana-pill");
    const copaEstadoPill = $("copa-estado-pill");
    const btnCopaActual = $("btn-copa-actual");
    const btnCopaAnterior = $("btn-copa-anterior");
    const btnCopaTabBarrios = $("btn-copa-tab-barrios");
    const btnCopaTabJugadores = $("btn-copa-tab-jugadores");
    const copaError = $("copa-error");
    const copaLoading = $("copa-loading");
    const copaErrorCard = $("copa-error-card");
    const copaErrorTexto = $("copa-error-texto");
    const copaPanelBarrios = $("copa-panel-barrios");
    const copaPanelJugadores = $("copa-panel-jugadores");
    const copaCampeonCard = $("copa-campeon-card");
    const copaCampeonEscudo = $("copa-campeon-escudo");
    const copaCampeonNombre = $("copa-campeon-nombre");
    const copaCampeonSub = $("copa-campeon-sub");
    const copaPodio = $("copa-podio");
    const btnCopaRegla = $("btn-copa-regla");
    const copaReglaBox = $("copa-regla-box");
    const copaBarriosLista = $("copa-barrios-lista");
    const copaJugadoresSub = $("copa-jugadores-sub");
    const copaJugadoresLista = $("copa-jugadores-lista");
    const copaJugadoresVacio = $("copa-jugadores-vacio");
    const copaMiPosicionCard = $("copa-mi-posicion-card");
    const copaMiPosicionRow = $("copa-mi-posicion-row");

    let copaPeriodo = "actual"; // "actual" | "anterior"
    let copaVista = "barrios";  // "barrios" | "jugadores"

    const barrioTabEscudo = $("barrio-tab-escudo");
    const barrioTabTitulo = $("barrio-tab-titulo");
    const barrioTabZona = $("barrio-tab-zona");
    const barrioTabPuesto = $("barrio-tab-puesto");
    const barrioInvitadoCard = $("barrio-invitado-card");
    const barrioContenido = $("barrio-contenido");
    const barrioTabError = $("barrio-tab-error");
    const barrioLoading = $("barrio-loading");
    const barrioErrorCard = $("barrio-error-card");
    const barrioErrorTexto = $("barrio-error-texto");
    const barrioDatos = $("barrio-datos");
    const barrioTabRegresiva = $("barrio-tab-regresiva");
    const barrioStatPuntos = $("barrio-stat-puntos");
    const barrioStatVecinos = $("barrio-stat-vecinos");
    const barrioStatPartidas = $("barrio-stat-partidas");
    const barrioContextoRival = $("barrio-contexto-rival");
    const barrioMiPct = $("barrio-mi-pct");
    const barrioMiAporteTexto = $("barrio-mi-aporte-texto");
    const barrioMiAporteBarra = $("barrio-mi-aporte-barra");
    const barrioJugadoresLista = $("barrio-jugadores-lista");
    const barrioJugadoresVacio = $("barrio-jugadores-vacio");
    const btnBarrioIrInicio = $("btn-barrio-ir-inicio");
    const btnBarrioCompartir = $("btn-barrio-compartir");
    const barrioShareMsg = $("barrio-share-msg");

    const btnAbrirEditarPerfil = $("btn-abrir-editar-perfil");
    const perfilAvatarSlot = $("perfil-avatar-slot");
    const perfilNombre = $("perfil-nombre");
    const perfilUsernameTag = $("perfil-username-tag");
    const perfilBarrioRow = $("perfil-barrio-row");
    const perfilBarrioEscudo = $("perfil-barrio-escudo");
    const perfilBarrioTexto = $("perfil-barrio-texto");
    const perfilRolBadge = $("perfil-rol-badge");
    const perfilFeedback = $("perfil-feedback");
    const perfilNuevoCard = $("perfil-nuevo-card");
    const perfilNuevoDesc = $("perfil-nuevo-desc");
    const perfilStatsStrip = $("perfil-stats-strip");
    const perfilStatSemana = $("perfil-stat-semana");
    const perfilStatPartidas = $("perfil-stat-partidas");
    const perfilStatInsignias = $("perfil-stat-insignias");
    const perfilPartidas = $("perfil-partidas");
    const perfilEstadoCuenta = $("perfil-estado-cuenta");
    const perfilInsigniasCard = $("perfil-insignias-card");
    const perfilInsigniasResumen = $("perfil-insignias-resumen");
    const perfilInsigniasGrid = $("perfil-insignias-grid");
    const perfilHealthTexto = $("perfil-health-texto");
    const perfilAdminSection = $("perfil-admin-section");

    // Editar perfil (D2)
    const editarAvatarPreview = $("editar-avatar-preview");
    const editarAvatarGrid = $("editar-avatar-grid");
    const editarNombre = $("editar-nombre");
    const editarNombreErr = $("editar-nombre-err");
    const editarUsername = $("editar-username");
    const editarBarrioEscudo = $("editar-barrio-escudo");
    const editarBarrioNombre = $("editar-barrio-nombre");
    const editarMensaje = $("editar-mensaje");
    const btnEditarGuardar = $("btn-editar-guardar");
    let avatarSeleccionadoEdicion = "clasico";

    // Mis insignias (D3)
    const insProgresoPill = $("ins-progreso-pill");
    const insTotalTexto = $("ins-total-texto");
    const insProgresoBarra = $("ins-progreso-barra");
    const insObtenidasLista = $("ins-obtenidas-lista");
    const insObtenidasVacio = $("ins-obtenidas-vacio");
    const insPendientesLista = $("ins-pendientes-lista");
    const insTodasCompletas = $("ins-todas-completas");
    let ultimoProgresoCategorias = [];

    // Partida (B2 / B3 / B4)
    const juegoProgresoTexto = $("juego-progreso-texto");
    const juegoProgresoBarra = $("juego-progreso-barra");
    const juegoCategoria = $("juego-categoria");
    const juegoEnunciado = $("juego-enunciado");
    const juegoError = $("juego-error");
    const juegoEnviando = $("juego-enviando");
    const juegoEnviandoTexto = $("juego-enviando-texto");
    const btnContinuar = $("btn-continuar");
    const juegoEscudoSlot = $("juego-escudo-slot");
    const juegoFooterTexto = $("juego-footer-texto");
    const optionBtns = Array.from(document.querySelectorAll(".answer-option"));

    // Resultado (B6 / B7)
    const resTitulo = $("res-titulo");
    const resAciertos = $("res-aciertos");
    const resPuntos = $("res-puntos");
    const resExamenPill = $("res-examen-pill");
    const resEscudoSlot = $("res-escudo-slot");
    const resEstadoTitulo = $("res-estado-titulo");
    const resEstadoSub = $("res-estado-sub");
    const resNivelCard = $("res-nivel-card");
    const resNivelTexto = $("res-nivel-texto");
    const resInsigniaCard = $("res-insignia-card");
    const resInsigniasTexto = $("res-insignias-texto");
    const btnResRanking = $("btn-res-ranking");

    // Resultado no confirmado (E8)
    const e8Mensaje = $("e8-mensaje");
    const btnE8Verificar = $("btn-e8-verificar");

    // Admin
    const admMensaje = $("adm-mensaje");
    const admListado = $("adm-listado");
    const admReporteSalida = $("adm-reporte-salida");

    function cargarSesionGuardada() {
        try {
            const raw = sessionStorage.getItem("preguntalos_sesion");
            if (!raw) return null;
            const parsed = JSON.parse(raw);
            if (parsed && parsed.token && parsed.usuario && parsed.rol) {
                return parsed;
            }
        } catch (_) {
            // Ignora storage corrupto
        }
        return null;
    }

    function guardarSesion(nueva) {
        sesion = nueva;
        try {
            if (nueva) {
                sessionStorage.setItem("preguntalos_sesion", JSON.stringify({
                    token: nueva.token,
                    usuario: nueva.usuario,
                    rol: nueva.rol,
                    nombreVisible: nueva.nombreVisible || null,
                    avatar: nueva.avatar || "clasico",
                    barrioId: nueva.barrioId || null,
                    barrio: nueva.barrio || null,
                    escudo: nueva.escudo || null
                }));
            } else {
                sessionStorage.removeItem("preguntalos_sesion");
            }
        } catch (_) {
            // Sigue funcionando en memoria
        }
    }

    function parsearCamposPipe(texto) {
        const mapa = {};
        if (!texto) return mapa;
        for (const parte of texto.split("|")) {
            const idx = parte.indexOf("=");
            if (idx > 0) {
                const k = parte.slice(0, idx).trim().toLowerCase();
                const v = parte.slice(idx + 1).trim();
                mapa[k] = v;
            }
        }
        return mapa;
    }

    function setAlert(el, texto, tipo) {
        el.textContent = texto;
        el.className = "alert-box" + (tipo === "error" ? " alert-error" : tipo === "ok" ? " alert-ok" : "");
        el.classList.remove("hidden");
    }

    function mostrarPantalla(cual) {
        vistaLogin.classList.toggle("hidden", cual !== "login");
        vistaRegistro.classList.toggle("hidden", cual !== "registro");
        vistaSesionVencida.classList.toggle("hidden", cual !== "sesion-vencida");
        vistaElegirBarrio.classList.toggle("hidden", cual !== "elegir-barrio");
        vistaEditarPerfil.classList.toggle("hidden", cual !== "editar-perfil");
        vistaInsignias.classList.toggle("hidden", cual !== "insignias");
        vistaApp.classList.toggle("hidden", cual !== "app");
        vistaPartida.classList.toggle("hidden", cual !== "partida");
        vistaResultado.classList.toggle("hidden", cual !== "resultado");
        vistaResultadoPendiente.classList.toggle("hidden", cual !== "resultado-pendiente");
        modalAbandono.classList.add("hidden");
    }

    function crearAvatarSvg(clave, sizePx) {
        const s = sizePx || 36;
        const svgNS = "http://www.w3.org/2000/svg";
        const svg = document.createElementNS(svgNS, "svg");
        svg.setAttribute("viewBox", "0 0 40 40");
        svg.setAttribute("width", String(s));
        svg.setAttribute("height", String(s));
        svg.setAttribute("fill", "none");

        const el = (tag, attrs) => {
            const node = document.createElementNS(svgNS, tag);
            for (const [k, v] of Object.entries(attrs)) {
                node.setAttribute(k, String(v));
            }
            return node;
        };

        const item = AVATARES_CATALOGO.find((a) => a.clave === (clave || "").toLowerCase()) || AVATARES_CATALOGO[0];
        svg.appendChild(el("rect", { x: 0, y: 0, width: 40, height: 40, fill: item.bg }));

        switch (item.clave) {
            case "mate":
                svg.appendChild(el("path", { d: "M13 18H27L25.5 30C25 32.5 22.8 34 20 34C17.2 34 15 32.5 14.5 30L13 18Z", fill: "#C83E2B", stroke: "#141413", "stroke-width": 2.2 }));
                svg.appendChild(el("rect", { x: 11.5, y: 15, width: 17, height: 4, rx: 2, fill: "#D4A441", stroke: "#141413", "stroke-width": 2 }));
                svg.appendChild(el("line", { x1: 23, y1: 15, x2: 28, y2: 7, stroke: "#141413", "stroke-width": 2.4, "stroke-linecap": "round" }));
                break;
            case "pelota":
                svg.appendChild(el("circle", { cx: 20, cy: 20, r: 12, fill: "#FAF6ED", stroke: "#141413", "stroke-width": 2.2 }));
                svg.appendChild(el("polygon", { points: "20,13 25,17 23,23 17,23 15,17", fill: "#141413" }));
                svg.appendChild(el("line", { x1: 20, y1: 8, x2: 20, y2: 13, stroke: "#141413", "stroke-width": 2 }));
                svg.appendChild(el("line", { x1: 25, y1: 17, x2: 31, y2: 15, stroke: "#141413", "stroke-width": 2 }));
                svg.appendChild(el("line", { x1: 15, y1: 17, x2: 9, y2: 15, stroke: "#141413", "stroke-width": 2 }));
                break;
            case "musica":
                svg.appendChild(el("path", { d: "M17 27V12L30 9V24", stroke: "#141413", "stroke-width": 2.5, "stroke-linecap": "round", "stroke-linejoin": "round" }));
                svg.appendChild(el("circle", { cx: 14, cy: 27, r: 3.5, fill: "#C83E2B", stroke: "#141413", "stroke-width": 2 }));
                svg.appendChild(el("circle", { cx: 27, cy: 24, r: 3.5, fill: "#2557D6", stroke: "#141413", "stroke-width": 2 }));
                break;
            case "lectura":
                svg.appendChild(el("circle", { cx: 14, cy: 20, r: 5.5, fill: "#FAF6ED", stroke: "#141413", "stroke-width": 2.2 }));
                svg.appendChild(el("circle", { cx: 26, cy: 20, r: 5.5, fill: "#FAF6ED", stroke: "#141413", "stroke-width": 2.2 }));
                svg.appendChild(el("line", { x1: 19.5, y1: 20, x2: 20.5, y2: 20, stroke: "#141413", "stroke-width": 2.2 }));
                svg.appendChild(el("path", { d: "M12 12C15 10 25 10 28 12", stroke: "#2557D6", "stroke-width": 2.5, "stroke-linecap": "round" }));
                break;
            case "estrella":
                svg.appendChild(el("polygon", {
                    points: "20,7 23.8,15 32.5,16.2 26.2,22.2 27.8,31 20,26.8 12.2,31 13.8,22.2 7.5,16.2 16.2,15",
                    fill: "#D4A441", stroke: "#141413", "stroke-width": 2.2, "stroke-linejoin": "round"
                }));
                break;
            default:
                svg.appendChild(el("circle", { cx: 20, cy: 14.5, r: 6.2, fill: "#D99B78", stroke: "#141413", "stroke-width": 2.2 }));
                svg.appendChild(el("path", { d: "M8 35C8 27.8 13.2 23.5 20 23.5C26.8 23.5 32 27.8 32 35", fill: "#2557D6", stroke: "#141413", "stroke-width": 2.2 }));
                break;
        }
        return svg;
    }

    function montarAvatar(contenedor, clave, sizePx) {
        if (!contenedor) return;
        contenedor.textContent = "";
        contenedor.appendChild(crearAvatarSvg(clave, sizePx));
    }

    function crearIconoCategoriaSvg(categoria) {
        const svgNS = "http://www.w3.org/2000/svg";
        const svg = document.createElementNS(svgNS, "svg");
        svg.setAttribute("viewBox", "0 0 24 24");
        svg.setAttribute("width", "22");
        svg.setAttribute("height", "22");
        svg.setAttribute("fill", "none");
        svg.setAttribute("stroke", "currentColor");
        svg.setAttribute("stroke-width", "2");
        svg.setAttribute("stroke-linecap", "round");
        svg.setAttribute("stroke-linejoin", "round");

        const el = (tag, attrs) => {
            const node = document.createElementNS(svgNS, tag);
            for (const [k, v] of Object.entries(attrs)) {
                node.setAttribute(k, String(v));
            }
            return node;
        };

        switch (categoria) {
            case "historia":
                svg.appendChild(el("path", { d: "M4 19h16M6 19V9M10 19V9M14 19V9M18 19V9M3 9l9-5 9 5H3z" }));
                break;
            case "ciencia":
                svg.appendChild(el("path", { d: "M9 3h6M10 3v6l-5 9a2 2 0 0 0 1.7 3h10.6a2 2 0 0 0 1.7-3l-5-9V3" }));
                break;
            case "deporte":
                svg.appendChild(el("circle", { cx: 12, cy: 12, r: 8 }));
                svg.appendChild(el("path", { d: "M12 4v16M4 12h16" }));
                break;
            case "geografia":
                svg.appendChild(el("circle", { cx: 12, cy: 12, r: 9 }));
                svg.appendChild(el("path", { d: "M3 12h18M12 3a13 13 0 0 1 0 18M12 3a13 13 0 0 0 0 18" }));
                break;
            case "matematica":
                svg.appendChild(el("path", { d: "M5 8h6M8 5v6M14 8h6M5 17h6M14 15l5 5M19 15l-5 5" }));
                break;
            default: // arte
                svg.appendChild(el("path", { d: "M12 3a9 9 0 1 0 0 18h1.5a2.5 2.5 0 0 0 0-5H12a2 2 0 0 1 0-4h4.5A4.5 4.5 0 0 0 12 3z" }));
                break;
        }
        return svg;
    }

    // ===================== ESCUDOS SVG POR BARRIO (COMPONENTES REUTILIZABLES) =====================

    function crearEscudoBarrioSvg(clave, widthPx) {
        const w = widthPx || 36;
        const h = Math.round((w * 74) / 64);
        const svgNS = "http://www.w3.org/2000/svg";
        const clipId = "escudo-clip-" + (++contadorEscudoSvg);

        const svg = document.createElementNS(svgNS, "svg");
        svg.setAttribute("viewBox", "0 0 64 74");
        svg.setAttribute("width", String(w));
        svg.setAttribute("height", String(h));
        svg.setAttribute("fill", "none");

        const el = (tag, attrs) => {
            const node = document.createElementNS(svgNS, tag);
            for (const [k, v] of Object.entries(attrs)) {
                node.setAttribute(k, String(v));
            }
            return node;
        };

        const dOuter = "M8 6H56V39C56 54.5 43.5 64 32 69C20.5 64 8 54.5 8 39V6Z";
        const dInner = "M10 8H54V39C54 53 42.5 62 32 66.8C21.5 62 10 53 10 39V8Z";

        svg.appendChild(el("path", { d: dOuter, fill: "#FAF6ED" }));

        const clip = el("clipPath", { id: clipId });
        clip.appendChild(el("path", { d: dInner }));
        svg.appendChild(clip);

        const g = el("g", { "clip-path": "url(#" + clipId + ")" });

        switch ((clave || "").toLowerCase()) {
            case "almagro":
                g.appendChild(el("rect", { x: 8, y: 8, width: 16, height: 60, fill: "#2557D6" }));
                g.appendChild(el("rect", { x: 24, y: 8, width: 16, height: 60, fill: "#141413" }));
                g.appendChild(el("rect", { x: 40, y: 8, width: 16, height: 60, fill: "#2557D6" }));
                g.appendChild(el("rect", { x: 8, y: 28, width: 48, height: 10, fill: "#FAF6ED", stroke: "#141413", "stroke-width": 2.5 }));
                break;
            case "belgrano":
                g.appendChild(el("rect", { x: 8, y: 8, width: 48, height: 60, fill: "#FAF6ED" }));
                g.appendChild(el("path", { d: "M6 52L56 14V28L6 66V52Z", fill: "#2557D6", stroke: "#141413", "stroke-width": 2.5 }));
                g.appendChild(el("circle", { cx: 22, cy: 23, r: 6, fill: "#D4A441", stroke: "#141413", "stroke-width": 2.5 }));
                break;
            case "caballito":
                g.appendChild(el("rect", { x: 8, y: 8, width: 48, height: 60, fill: "#1F7A4C" }));
                g.appendChild(el("rect", { x: 25, y: 8, width: 14, height: 60, fill: "#FAF6ED", stroke: "#141413", "stroke-width": 2.5 }));
                g.appendChild(el("circle", { cx: 32, cy: 36, r: 7, fill: "#D4A441", stroke: "#141413", "stroke-width": 2.5 }));
                break;
            case "flores":
                g.appendChild(el("rect", { x: 8, y: 8, width: 48, height: 30, fill: "#EB5E4B" }));
                g.appendChild(el("rect", { x: 8, y: 38, width: 48, height: 30, fill: "#FAF6ED" }));
                g.appendChild(el("line", { x1: 8, y1: 38, x2: 56, y2: 38, stroke: "#141413", "stroke-width": 3 }));
                g.appendChild(el("polygon", { points: "32,25 43,38 32,51 21,38", fill: "#D4A441", stroke: "#141413", "stroke-width": 2.5 }));
                break;
            case "la-matanza":
                g.appendChild(el("rect", { x: 8, y: 8, width: 16, height: 60, fill: "#D4A441" }));
                g.appendChild(el("rect", { x: 24, y: 8, width: 16, height: 60, fill: "#141413" }));
                g.appendChild(el("rect", { x: 40, y: 8, width: 16, height: 60, fill: "#D4A441" }));
                g.appendChild(el("path", { d: "M8 42L32 54L56 42V54L32 66L8 54V42Z", fill: "#C83E2B", stroke: "#141413", "stroke-width": 2.5 }));
                break;
            case "moron":
                g.appendChild(el("rect", { x: 8, y: 8, width: 48, height: 60, fill: "#FAF6ED" }));
                g.appendChild(el("path", { d: "M6 16L58 48V62L6 30V16Z", fill: "#C83E2B", stroke: "#141413", "stroke-width": 2.5 }));
                g.appendChild(el("circle", { cx: 43, cy: 22, r: 6, fill: "#141413" }));
                break;
            case "palermo":
                g.appendChild(el("rect", { x: 8, y: 8, width: 24, height: 30, fill: "#2557D6" }));
                g.appendChild(el("rect", { x: 32, y: 8, width: 24, height: 30, fill: "#EB5E4B" }));
                g.appendChild(el("rect", { x: 8, y: 38, width: 24, height: 30, fill: "#EB5E4B" }));
                g.appendChild(el("rect", { x: 32, y: 38, width: 24, height: 30, fill: "#2557D6" }));
                g.appendChild(el("circle", { cx: 32, cy: 38, r: 9, fill: "#FAF6ED", stroke: "#141413", "stroke-width": 3 }));
                break;
            case "recoleta":
                g.appendChild(el("rect", { x: 8, y: 8, width: 24, height: 60, fill: "#141413" }));
                g.appendChild(el("rect", { x: 32, y: 8, width: 24, height: 60, fill: "#D4A441" }));
                g.appendChild(el("path", { d: "M8 28L32 18L56 28V38L32 28L8 38V28Z", fill: "#FAF6ED", stroke: "#141413", "stroke-width": 2.5 }));
                break;
            default:
                g.appendChild(el("rect", { x: 8, y: 8, width: 24, height: 60, fill: "#2557D6" }));
                g.appendChild(el("rect", { x: 32, y: 8, width: 24, height: 60, fill: "#EB5E4B" }));
                g.appendChild(el("path", { d: "M6 27L58 17V29L6 39V27Z", fill: "#FAF6ED", stroke: "#141413", "stroke-width": 3 }));
                g.appendChild(el("circle", { cx: 32, cy: 43, r: 8, fill: "#D4A441", stroke: "#141413", "stroke-width": 3 }));
                break;
        }

        svg.appendChild(g);
        svg.appendChild(el("path", { d: dOuter, stroke: "#141413", "stroke-width": 4.2 }));
        return svg;
    }

    function montarEscudo(contenedor, clave, widthPx) {
        if (!contenedor) return;
        contenedor.textContent = "";
        contenedor.appendChild(crearEscudoBarrioSvg(clave, widthPx));
    }

    function normalizarTexto(str) {
        return (str || "")
            .normalize("NFD")
            .replace(/[\u0300-\u036f]/g, "")
            .toLowerCase()
            .trim();
    }

    function setFieldError(inputEl, errEl, mensaje) {
        if (mensaje) {
            inputEl.classList.add("is-invalid");
            inputEl.setAttribute("aria-invalid", "true");
            errEl.textContent = mensaje;
            errEl.classList.remove("hidden");
        } else {
            inputEl.classList.remove("is-invalid");
            inputEl.removeAttribute("aria-invalid");
            errEl.textContent = "";
            errEl.classList.add("hidden");
        }
    }

    function validarUsernameCliente(valor, estrictoRegistro) {
        const limpio = (valor || "").trim();
        if (!limpio) {
            return "Ingresá tu nombre de usuario.";
        }
        if (limpio.length < 3 || limpio.length > 50) {
            return "Debe tener entre 3 y 50 caracteres.";
        }
        if (estrictoRegistro && !PATRON_USERNAME.test(limpio)) {
            return "Solo letras, números, '_', '.' o '-' (sin espacios).";
        }
        return null;
    }

    function validarPasswordCliente(valor, estrictoRegistro) {
        if (!valor) {
            return "Ingresá tu contraseña.";
        }
        if (estrictoRegistro && valor.length < 6) {
            return "La contraseña debe tener al menos 6 caracteres.";
        }
        return null;
    }

    function actualizarChecklistRegistro() {
        const u = regUsuario.value.trim();
        const p = regPassword.value;
        const userOk = u.length >= 3 && u.length <= 50 && PATRON_USERNAME.test(u);
        const passOk = p.length >= 6 && p.length <= 100;
        reqUserValid.classList.toggle("is-met", userOk);
        reqPassLen.classList.toggle("is-met", passOk);
    }

    function abrirPantallaSesionVencida(mensajeServidor) {
        const usuarioPrevio = sesion ? sesion.usuario : ultimoUsuarioConocido;
        guardarSesion(null);
        partida.activa = false;
        partida.esperandoContinuar = false;
        partida.siguientePaso = null;

        reloginUsuario.value = usuarioPrevio || "";
        reloginPassword.value = "";
        setFieldError(reloginUsuario, reloginUsuarioErr, null);
        setFieldError(reloginPassword, reloginPasswordErr, null);
        reloginMensaje.classList.add("hidden");
        e9Subtitulo.textContent = mensajeServidor
            ? mensajeServidor
            : "Volvé a iniciar sesión para continuar jugando";

        mostrarPantalla("sesion-vencida");
    }

    function activarTab(nombre) {
        tabActiva = nombre;
        document.querySelectorAll(".nav-item").forEach((btn) => {
            btn.classList.toggle("active", btn.dataset.nav === nombre);
        });
        $("tab-inicio").classList.toggle("hidden", nombre !== "inicio");
        $("tab-copa").classList.toggle("hidden", nombre !== "copa");
        $("tab-barrio").classList.toggle("hidden", nombre !== "barrio");
        $("tab-perfil").classList.toggle("hidden", nombre !== "perfil");

        if (nombre === "inicio") {
            cargarResumenInicio();
        } else if (nombre === "copa") {
            cargarCopa();
        } else if (nombre === "barrio") {
            cargarMiBarrio();
        } else if (nombre === "perfil") {
            cargarPerfil();
        }
    }

    let healthEnCurso = false;

    async function consultarHealth() {
        if (healthEnCurso) return;
        healthEnCurso = true;
        btnHealthAuth.textContent = "● Verificando...";
        btnHealthAuth.className = "health-pill";
        perfilHealthTexto.textContent = "Verificando...";
        const controller = (typeof AbortController !== "undefined") ? new AbortController() : null;
        const timer = controller ? setTimeout(() => controller.abort(), 5000) : null;
        try {
            const res = await fetch("/api/health", {
                cache: "no-store",
                signal: controller ? controller.signal : undefined
            });
            const data = await res.json();
            const campos = parsearCamposPipe(data.mensaje || "");
            const estado = campos.estado || (res.ok ? "UP" : "DEGRADED");
            const pers = campos.persistencia || "?";
            const etiqueta = estado + " · " + pers;
            btnHealthAuth.textContent = "● " + etiqueta;
            btnHealthAuth.className = "health-pill " + (estado === "UP" ? "up" : "down");
            perfilHealthTexto.textContent = etiqueta + (campos.bd ? " (BD: " + campos.bd + ")" : "");
        } catch (_) {
            btnHealthAuth.textContent = "● SIN CONEXIÓN";
            btnHealthAuth.className = "health-pill down";
            perfilHealthTexto.textContent = "Sin conexión con el servidor";
        } finally {
            if (timer) clearTimeout(timer);
            healthEnCurso = false;
        }
    }

    async function enviarComando(recurso, accion, parametros) {
        const payload = { recurso, accion };
        if (parametros) {
            payload.parametros = parametros;
        }
        const headers = { "Content-Type": "application/json" };
        if (sesion && sesion.token) {
            headers["Authorization"] = "Bearer " + sesion.token;
        }

        const res = await fetch("/api/comando", {
            method: "POST",
            headers,
            body: JSON.stringify(payload),
            cache: "no-store"
        });

        let data;
        try {
            data = await res.json();
        } catch (_) {
            data = { ok: false, mensaje: "Respuesta inválida del servidor." };
        }

        if (res.status === 401 && recurso !== "auth") {
            abrirPantallaSesionVencida(data.mensaje || "Tu sesión venció por inactividad. Volvé a iniciar sesión.");
        }

        return { status: res.status, data };
    }

    function renderizarEstadoSesion() {
        if (!sesion) {
            mostrarPantalla("login");
            return;
        }

        const esAdmin = sesion.rol === "ADMIN";
        const esInvitado = sesion.rol === "INVITADO";

        // Onboarding A5 obligatorio (una sola vez) para cuentas registradas sin barrio
        if (!esInvitado && !sesion.barrio) {
            abrirSelectorBarrio();
            return;
        }

        const nombreMostrado = sesion.nombreVisible || sesion.usuario;
        const avatarClave = sesion.avatar || "clasico";

        montarAvatar(homeAvatarSlot, avatarClave, 36);
        homeSaludo.textContent = "Hola, " + nombreMostrado;
        if (esInvitado || esAdmin) {
            homeRolPill.textContent = sesion.rol;
            homeRolPill.classList.remove("hidden");
        } else {
            homeRolPill.classList.add("hidden");
        }

        montarEscudo(homeEscudoSlot, esInvitado ? null : sesion.escudo, 44);
        homeBarrioTitulo.textContent = (!esInvitado && sesion.barrio)
            ? sesion.barrio.toUpperCase()
            : "LIGA DE BARRIOS";
        homeSubPill.textContent = esInvitado
            ? "Modo invitado"
            : (sesion.barrio ? "Tu barrio · Liga de Barrios" : "Cuenta registrada");
        homeCopaSub.textContent = esInvitado
            ? "Disponible para cuentas registradas"
            : "Consultá las mejores posiciones";

        // Tab Mi Barrio (cabecera inicial antes de cargar detalle en vivo)
        montarEscudo(barrioTabEscudo, esInvitado ? null : sesion.escudo, 56);
        barrioInvitadoCard.classList.toggle("hidden", !esInvitado);
        barrioContenido.classList.toggle("hidden", esInvitado);
        if (esInvitado) {
            barrioTabTitulo.textContent = "MI BARRIO";
            barrioTabZona.classList.add("hidden");
            barrioTabPuesto.textContent = "Solo cuentas registradas";
        } else {
            barrioTabTitulo.textContent = (sesion.barrio || "MI BARRIO").toUpperCase();
            barrioTabPuesto.textContent = "Cargando puesto...";
            btnBarrioIrInicio.textContent = "Jugar por " + sesion.barrio;
        }

        // Tab Perfil (D1)
        montarAvatar(perfilAvatarSlot, avatarClave, 56);
        btnAbrirEditarPerfil.classList.toggle("hidden", esInvitado);
        perfilNombre.textContent = nombreMostrado;
        if (!esInvitado && nombreMostrado.toLowerCase() !== sesion.usuario.toLowerCase()) {
            perfilUsernameTag.textContent = "@" + sesion.usuario;
            perfilUsernameTag.classList.remove("hidden");
        } else {
            perfilUsernameTag.classList.add("hidden");
        }
        if (!esInvitado && sesion.barrio) {
            montarEscudo(perfilBarrioEscudo, sesion.escudo, 20);
            perfilBarrioTexto.textContent = "Representás a " + sesion.barrio;
            perfilBarrioRow.classList.remove("hidden");
        } else {
            perfilBarrioRow.classList.add("hidden");
        }
        perfilRolBadge.textContent = "Rol: " + sesion.rol;
        perfilStatsStrip.classList.toggle("hidden", esInvitado);
        perfilPartidas.classList.toggle("hidden", !esInvitado);
        perfilAdminSection.classList.toggle("hidden", !esAdmin);
        perfilInsigniasCard.classList.toggle("hidden", esInvitado);

        mostrarPantalla("app");
        activarTab(tabActiva || "inicio");
    }

    // ===================== PANTALLA A5: SELECCIÓN DE BARRIO =====================

    function actualizarBotonConfirmarBarrio() {
        if (barrioSeleccionado) {
            btnBarrioConfirmar.disabled = false;
            btnBarrioConfirmar.textContent = "Representar a " + barrioSeleccionado.nombre;
        } else {
            btnBarrioConfirmar.disabled = true;
            btnBarrioConfirmar.textContent = "Elegí un barrio para continuar";
        }
    }

    function renderizarListaBarrios(filtroTexto) {
        const q = normalizarTexto(filtroTexto);
        btnBarrioLimpiarX.classList.toggle("hidden", !filtroTexto);

        const filtrados = !q
            ? catalogoBarrios
            : catalogoBarrios.filter((b) =>
                normalizarTexto(b.nombre).includes(q) || normalizarTexto(b.zona).includes(q));

        barrioLista.textContent = "";

        if (filtrados.length === 0) {
            barrioVacio.classList.remove("hidden");
            return;
        }
        barrioVacio.classList.add("hidden");

        for (const b of filtrados) {
            const seleccionado = barrioSeleccionado && barrioSeleccionado.id === b.id;
            const btn = document.createElement("button");
            btn.type = "button";
            btn.className = "barrio-item" + (seleccionado ? " is-selected" : "");
            btn.setAttribute("role", "radio");
            btn.setAttribute("aria-checked", seleccionado ? "true" : "false");

            const left = document.createElement("div");
            left.className = "barrio-item-left";
            left.appendChild(crearEscudoBarrioSvg(b.escudo, 36));

            const info = document.createElement("div");
            info.className = "barrio-item-info";
            const nombre = document.createElement("span");
            nombre.className = "title-md";
            nombre.textContent = b.nombre;
            const meta = document.createElement("span");
            meta.className = "barrio-item-meta";
            meta.textContent = seleccionado ? "Seleccionado · " + b.zona : b.zona;
            info.appendChild(nombre);
            info.appendChild(meta);
            left.appendChild(info);

            const radio = document.createElement("span");
            radio.className = "barrio-radio";
            radio.setAttribute("aria-hidden", "true");
            if (seleccionado) {
                radio.textContent = "✓";
            }

            btn.appendChild(left);
            btn.appendChild(radio);
            btn.addEventListener("click", () => {
                barrioSeleccionado = b;
                barrioError.classList.add("hidden");
                actualizarBotonConfirmarBarrio();
                renderizarListaBarrios(barrioBuscar.value);
            });
            barrioLista.appendChild(btn);
        }
    }

    async function abrirSelectorBarrio() {
        barrioSeleccionado = null;
        barrioBuscar.value = "";
        barrioError.classList.add("hidden");
        barrioVacio.classList.add("hidden");
        barrioLista.textContent = "";
        actualizarBotonConfirmarBarrio();
        mostrarPantalla("elegir-barrio");

        try {
            // Verifica si la cuenta ya tenia barrio en el servidor (ej. sessionStorage viejo)
            const resActual = await enviarComando("barrio", "actual");
            if (resActual.status === 401) return;
            if (resActual.data.ok) {
                const campos = parsearCamposPipe(resActual.data.mensaje);
                if (campos.barrio) {
                    guardarSesion({
                        ...sesion,
                        barrioId: campos.barrioid ? parseInt(campos.barrioid, 10) : null,
                        barrio: campos.barrio,
                        escudo: campos.escudo || null
                    });
                    renderizarEstadoSesion();
                    return;
                }
            }

            const { status, data } = await enviarComando("barrio", "listar");
            if (status === 401) return;
            if (!data.ok) {
                setAlert(barrioError, data.mensaje || "No se pudo cargar la lista de barrios.", "error");
                return;
            }
            const parsed = JSON.parse(data.mensaje || "[]");
            catalogoBarrios = Array.isArray(parsed) ? parsed : [];
            renderizarListaBarrios("");
        } catch (_) {
            setAlert(barrioError, "Error de red al cargar los barrios disponibles.", "error");
        }
    }

    async function confirmarEleccionBarrio() {
        if (!barrioSeleccionado) return;
        barrioError.classList.add("hidden");
        btnBarrioConfirmar.disabled = true;
        btnBarrioConfirmar.textContent = "Guardando barrio...";

        try {
            const { status, data } = await enviarComando("barrio", "elegir", {
                barrio_id: String(barrioSeleccionado.id)
            });
            if (status === 401) return;
            if (!data.ok) {
                setAlert(barrioError, data.mensaje || "No se pudo asignar el barrio.", "error");
                actualizarBotonConfirmarBarrio();
                return;
            }
            const campos = parsearCamposPipe(data.mensaje);
            guardarSesion({
                ...sesion,
                barrioId: campos.barrioid ? parseInt(campos.barrioid, 10) : barrioSeleccionado.id,
                barrio: campos.barrio || barrioSeleccionado.nombre,
                escudo: campos.escudo || barrioSeleccionado.escudo
            });
            tabActiva = "inicio";
            renderizarEstadoSesion();
        } catch (_) {
            setAlert(barrioError, "Error de red al guardar tu barrio. Intentá de nuevo.", "error");
            actualizarBotonConfirmarBarrio();
        }
    }

    // ===================== RESUMEN INICIO, COPA Y PERFIL =====================

    function parsearInsigniasTexto(texto) {
        const conteo = {};
        for (const cat of CATEGORIAS_CONOCIDAS) {
            conteo[cat] = 0;
        }
        let total = 0;
        if (!texto) return { conteo, total };

        for (const raw of texto.replace(/\r/g, "").split("\n")) {
            const linea = raw.trim();
            const m = /^([a-zA-Záéíóúñ]+)\s*:\s*(\d+)$/i.exec(linea);
            if (m) {
                const clave = m[1].toLowerCase();
                const valor = parseInt(m[2], 10);
                if (clave === "total") {
                    total = valor;
                } else if (Object.prototype.hasOwnProperty.call(conteo, clave)) {
                    conteo[clave] = valor;
                }
            }
        }
        return { conteo, total };
    }

    function crearProgresoVacio() {
        return CATEGORIAS_CONOCIDAS.map((cat) => ({
            categoria: cat,
            nombre: (CATEGORIAS_META[cat] && CATEGORIAS_META[cat].nombre) || cat,
            aciertosTotales: 0,
            nivelActual: 0,
            dificultadActual: 1,
            proximoObjetivo: 10,
            nivelMaximo: 3,
            insigniaActual: null
        }));
    }

    function calcularPorcentajeNivel(aciertos, nivel, proximoObjetivo) {
        if (nivel >= 3) return 100;
        const base = nivel === 0 ? 0 : nivel === 1 ? 10 : 25;
        const rango = Math.max(1, proximoObjetivo - base);
        return Math.max(0, Math.min(100, Math.round(((aciertos - base) / rango) * 100)));
    }

    function renderizarSelectorCategoriasInicio(listaProgreso, esInvitado) {
        if (!homeCategoriasGrid) return;
        const datos = (Array.isArray(listaProgreso) && listaProgreso.length > 0)
            ? listaProgreso
            : crearProgresoVacio();

        homeCategoriasGrid.textContent = "";
        for (const item of datos) {
            const btn = document.createElement("button");
            btn.type = "button";
            btn.className = "cat-tile";
            btn.dataset.categoria = item.categoria;

            const top = document.createElement("div");
            top.className = "cat-tile-top";

            const iconWrap = document.createElement("span");
            iconWrap.className = "cat-tile-icon";
            iconWrap.appendChild(crearIconoCategoriaSvg(item.categoria));

            const lvlPill = document.createElement("span");
            lvlPill.className = "pill " + (!esInvitado && item.nivelActual > 0 ? "pill-success" : "pill-muted");
            lvlPill.textContent = esInvitado ? "Dif. 1" : "Nv. " + item.nivelActual;

            top.appendChild(iconWrap);
            top.appendChild(lvlPill);

            const nombre = document.createElement("span");
            nombre.className = "cat-tile-name";
            nombre.textContent = item.nombre || item.categoria;

            const meta = document.createElement("span");
            meta.className = "cat-tile-meta";
            if (esInvitado) {
                meta.textContent = "5 preguntas · Invitado";
            } else if (item.nivelActual >= 3) {
                meta.textContent = item.aciertosTotales + " aciertos · Máximo ★";
            } else {
                meta.textContent = item.aciertosTotales + "/" + item.proximoObjetivo + " aciertos";
            }

            const track = document.createElement("div");
            track.className = "cat-mini-track";
            const fill = document.createElement("div");
            fill.className = "cat-mini-fill";
            fill.style.width = (esInvitado
                ? 0
                : calcularPorcentajeNivel(item.aciertosTotales, item.nivelActual, item.proximoObjetivo)) + "%";
            track.appendChild(fill);

            btn.appendChild(top);
            btn.appendChild(nombre);
            btn.appendChild(meta);
            btn.appendChild(track);
            btn.addEventListener("click", () => iniciarPartida("categoria", item.categoria));
            homeCategoriasGrid.appendChild(btn);
        }
    }

    async function cargarResumenInicio() {
        if (!sesion) return;
        homeError.classList.add("hidden");
        homeBadgeChips.textContent = "";

        if (sesion.rol === "INVITADO") {
            renderizarSelectorCategoriasInicio(crearProgresoVacio(), true);
            homePartidasStat.textContent = "Modo invitado";
            homeInsigniasStat.textContent = "Tus partidas no se guardan en el historial";
            return;
        }

        renderizarSelectorCategoriasInicio(ultimoProgresoCategorias, false);

        try {
            const [resSemana, resProg] = await Promise.all([
                enviarComando("copa", "mi_semana"),
                enviarComando("reporte", "progreso")
            ]);

            let totalNiveles = 0;
            if (resProg.data.ok) {
                const parsedProg = JSON.parse(resProg.data.mensaje || "[]");
                if (Array.isArray(parsedProg) && parsedProg.length > 0) {
                    ultimoProgresoCategorias = parsedProg;
                    renderizarSelectorCategoriasInicio(parsedProg, false);
                    for (const item of parsedProg) {
                        totalNiveles += (item.nivelActual || 0);
                        if (item.nivelActual > 0) {
                            const chip = document.createElement("span");
                            chip.className = "badge-mini earned";
                            chip.title = item.insigniaActual || (item.nombre + " " + item.nivelActual);
                            chip.textContent = item.categoria.slice(0, 2).toUpperCase() + item.nivelActual;
                            homeBadgeChips.appendChild(chip);
                        }
                    }
                }
            }

            if (resSemana.data.ok) {
                const s = JSON.parse(resSemana.data.mensaje || "{}");
                const ptsSem = s.puntosSemana || 0;
                const partSem = s.partidasSemana || 0;
                homePartidasStat.textContent = ptsSem + " pts esta semana";

                if (s.miBarrioPosicion) {
                    homeSubPill.textContent = "Puesto #" + s.miBarrioPosicion + " · " + (s.miBarrioPuntos || 0) + " pts";
                }
                if (s.etiquetaSemana && s.cuentaRegresiva) {
                    homeCopaSub.textContent = s.etiquetaSemana + " · " + s.cuentaRegresiva;
                }
                homeInsigniasStat.textContent = partSem + (partSem === 1 ? " partida semanal" : " partidas semanales")
                    + " · " + totalNiveles + (totalNiveles === 1 ? " insignia de nivel" : " insignias de nivel");
            }
        } catch (_) {
            homeInsigniasStat.textContent = "No se pudo actualizar el resumen.";
        }
    }

    // ===================== COPA SEMANAL (C1 / C2 / C3) =====================

    function actualizarControlesCopa() {
        btnCopaActual.classList.toggle("active", copaPeriodo === "actual");
        btnCopaAnterior.classList.toggle("active", copaPeriodo === "anterior");
        btnCopaTabBarrios.classList.toggle("active", copaVista === "barrios");
        btnCopaTabJugadores.classList.toggle("active", copaVista === "jugadores");
        copaPanelBarrios.classList.toggle("hidden", copaVista !== "barrios");
        copaPanelJugadores.classList.toggle("hidden", copaVista !== "jugadores");
        copaTitulo.textContent = copaPeriodo === "anterior" ? "COPA ANTERIOR" : "COPA SEMANAL";
    }

    function crearFilaJugadorCopa(j, resaltarUsuario) {
        const row = document.createElement("div");
        const esMio = resaltarUsuario && sesion && j.username.toLowerCase() === sesion.usuario.toLowerCase();
        row.className = "ranking-row" + (esMio ? " is-me" : "");

        const left = document.createElement("div");
        left.className = "ranking-left";

        const pos = document.createElement("span");
        pos.className = "ranking-pos";
        pos.textContent = j.posicion + "°";

        const escudo = crearEscudoBarrioSvg(j.barrioEscudo || null, 24);

        const info = document.createElement("div");
        info.className = "ranking-info";
        const name = document.createElement("span");
        name.textContent = j.username + (esMio ? " (vos)" : "");
        const sub = document.createElement("span");
        sub.className = "ranking-sub";
        const barrioTxt = j.barrioNombre ? j.barrioNombre + " · " : "";
        sub.textContent = barrioTxt + j.partidas + (j.partidas === 1 ? " partida" : " partidas");
        info.appendChild(name);
        info.appendChild(sub);

        left.appendChild(pos);
        left.appendChild(escudo);
        left.appendChild(info);

        const pts = document.createElement("span");
        pts.className = "ranking-pts";
        pts.textContent = j.puntos + " pts";

        row.appendChild(left);
        row.appendChild(pts);
        return row;
    }

    function renderizarPodioBarrios(barrios, miBarrioId) {
        copaPodio.textContent = "";
        if (!barrios || barrios.length < 3) return;

        // Orden visual clásico de podio: 2° izquierda, 1° centro, 3° derecha
        const orden = [barrios[1], barrios[0], barrios[2]];
        for (const b of orden) {
            const esPrimero = b.posicion === 1;
            const esMio = miBarrioId && b.barrioId === miBarrioId;
            const slot = document.createElement("div");
            slot.className = "podium-slot" + (esPrimero ? " is-first" : "") + (esMio ? " is-my-barrio" : "");

            const badge = document.createElement("span");
            badge.className = "podium-rank-badge";
            badge.textContent = b.posicion + "°";

            const escudo = crearEscudoBarrioSvg(b.escudo, esPrimero ? 42 : 34);

            const nombre = document.createElement("span");
            nombre.className = "podium-name";
            nombre.textContent = b.nombre;

            const pts = document.createElement("span");
            pts.className = "podium-pts";
            pts.textContent = b.puntos + " pts";

            slot.appendChild(badge);
            slot.appendChild(escudo);
            slot.appendChild(nombre);
            slot.appendChild(pts);
            copaPodio.appendChild(slot);
        }
    }

    async function cargarCopa() {
        if (!sesion) return;
        const esInvitado = sesion.rol === "INVITADO";
        copaInvitadoAviso.classList.toggle("hidden", !esInvitado);
        copaContenido.classList.toggle("hidden", esInvitado);
        if (esInvitado) return;

        actualizarControlesCopa();
        copaError.classList.add("hidden");
        copaErrorCard.classList.add("hidden");
        copaLoading.classList.remove("hidden");
        copaPanelBarrios.classList.add("hidden");
        copaPanelJugadores.classList.add("hidden");

        try {
            if (copaVista === "barrios") {
                const { status, data } = await enviarComando("copa", "barrios", { periodo: copaPeriodo });
                if (status === 401) return;
                if (!data.ok) {
                    copaLoading.classList.add("hidden");
                    copaErrorTexto.textContent = data.mensaje || "No se pudo cargar la Copa.";
                    copaErrorCard.classList.remove("hidden");
                    return;
                }
                const res = JSON.parse(data.mensaje || "{}");
                copaSemanaPill.textContent = res.etiquetaSemana || "—";
                copaEstadoPill.textContent = res.cuentaRegresiva || "—";
                copaEstadoPill.className = "pill " + (res.estado === "FINALIZADA" ? "pill-muted" : "pill-success");
                copaReglaBox.textContent = res.reglaCalculo || "";

                const lista = Array.isArray(res.barrios) ? res.barrios : [];

                // Banner campeón para Copa finalizada (c3)
                if (res.estado === "FINALIZADA" && lista.length > 0 && lista[0].puntos > 0) {
                    const camp = lista[0];
                    montarEscudo(copaCampeonEscudo, camp.escudo, 44);
                    copaCampeonNombre.textContent = camp.nombre.toUpperCase() + " · " + camp.puntos + " pts";
                    copaCampeonSub.textContent = res.miBarrioPosicion
                        ? "Tu barrio terminó en el puesto #" + res.miBarrioPosicion
                        : "Semana cerrada";
                    copaCampeonCard.classList.remove("hidden");
                } else {
                    copaCampeonCard.classList.add("hidden");
                }

                renderizarPodioBarrios(lista, res.miBarrioId);

                copaBarriosLista.textContent = "";
                for (const b of lista) {
                    const esMio = res.miBarrioId && b.barrioId === res.miBarrioId;
                    const row = document.createElement("div");
                    row.className = "ranking-row" + (esMio ? " is-my-barrio" : "");

                    const left = document.createElement("div");
                    left.className = "ranking-left";

                    const pos = document.createElement("span");
                    pos.className = "ranking-pos";
                    pos.textContent = "#" + b.posicion;

                    const escudo = crearEscudoBarrioSvg(b.escudo, 28);

                    const info = document.createElement("div");
                    info.className = "ranking-info";
                    const name = document.createElement("span");
                    name.textContent = b.nombre + (esMio ? " · Tu barrio" : "");
                    const sub = document.createElement("span");
                    sub.className = "ranking-sub";
                    sub.textContent = b.participantes + (b.participantes === 1 ? " vecino" : " vecinos")
                        + " · " + b.partidas + (b.partidas === 1 ? " partida" : " partidas");
                    info.appendChild(name);
                    info.appendChild(sub);

                    left.appendChild(pos);
                    left.appendChild(escudo);
                    left.appendChild(info);

                    const pts = document.createElement("span");
                    pts.className = "ranking-pts";
                    pts.textContent = b.puntos + " pts";

                    row.appendChild(left);
                    row.appendChild(pts);
                    copaBarriosLista.appendChild(row);
                }
                copaLoading.classList.add("hidden");
                copaPanelBarrios.classList.remove("hidden");
            } else {
                const { status, data } = await enviarComando("copa", "jugadores", {
                    periodo: copaPeriodo,
                    limite: "15"
                });
                if (status === 401) return;
                if (!data.ok) {
                    copaLoading.classList.add("hidden");
                    copaErrorTexto.textContent = data.mensaje || "No se pudo cargar el ranking de jugadores.";
                    copaErrorCard.classList.remove("hidden");
                    return;
                }
                const res = JSON.parse(data.mensaje || "{}");
                copaSemanaPill.textContent = res.etiquetaSemana || "—";
                copaEstadoPill.textContent = res.cuentaRegresiva || "—";
                copaEstadoPill.className = "pill " + (res.estado === "FINALIZADA" ? "pill-muted" : "pill-success");
                copaJugadoresSub.textContent = res.estado === "FINALIZADA"
                    ? "Mejores jugadores de la semana pasada"
                    : "Mejores jugadores de esta semana";

                const jugadores = Array.isArray(res.jugadores) ? res.jugadores : [];
                copaJugadoresLista.textContent = "";
                copaJugadoresVacio.classList.toggle("hidden", jugadores.length > 0);

                let aparezcoEnTop = false;
                for (const j of jugadores) {
                    if (sesion && j.username.toLowerCase() === sesion.usuario.toLowerCase()) {
                        aparezcoEnTop = true;
                    }
                    copaJugadoresLista.appendChild(crearFilaJugadorCopa(j, true));
                }

                if (!aparezcoEnTop && res.miPosicion) {
                    copaMiPosicionRow.textContent = "";
                    copaMiPosicionRow.appendChild(crearFilaJugadorCopa(res.miPosicion, true));
                    copaMiPosicionCard.classList.remove("hidden");
                } else {
                    copaMiPosicionCard.classList.add("hidden");
                }
                copaLoading.classList.add("hidden");
                copaPanelJugadores.classList.remove("hidden");
            }
        } catch (_) {
            copaLoading.classList.add("hidden");
            copaErrorTexto.textContent = "Error de red al consultar la Copa semanal. Revisá tu conexión e intentá otra vez.";
            copaErrorCard.classList.remove("hidden");
        }
    }

    // ===================== MI BARRIO (C4) =====================

    async function cargarMiBarrio() {
        if (!sesion || sesion.rol === "INVITADO") return;
        barrioTabError.classList.add("hidden");
        barrioErrorCard.classList.add("hidden");
        barrioShareMsg.classList.add("hidden");
        barrioDatos.classList.add("hidden");
        barrioLoading.classList.remove("hidden");

        try {
            const { status, data } = await enviarComando("copa", "mi_barrio", { periodo: "actual" });
            if (status === 401) return;
            if (!data.ok) {
                barrioLoading.classList.add("hidden");
                barrioErrorTexto.textContent = data.mensaje || "No se pudo cargar el detalle de tu barrio.";
                barrioErrorCard.classList.remove("hidden");
                return;
            }
            const d = JSON.parse(data.mensaje || "{}");
            montarEscudo(barrioTabEscudo, d.escudo || sesion.escudo, 56);
            barrioTabTitulo.textContent = (d.nombre || sesion.barrio || "MI BARRIO").toUpperCase();
            if (d.zona) {
                barrioTabZona.textContent = d.zona;
                barrioTabZona.classList.remove("hidden");
            }
            barrioTabPuesto.textContent = "Puesto #" + d.posicion + " de " + d.totalBarrios;
            barrioTabPuesto.className = "pill " + (d.posicion <= 3 ? "pill-success" : "pill-cream");

            barrioTabRegresiva.textContent = d.cuentaRegresiva || "";
            barrioStatPuntos.textContent = String(d.puntos || 0);
            barrioStatVecinos.textContent = String(d.participantes || 0);
            barrioStatPartidas.textContent = String(d.partidas || 0);

            if (d.puntos === 0) {
                barrioContextoRival.textContent = "Todavía no sumaron puntos esta semana. ¡Jugá una partida para abrir el marcador!";
            } else if (d.posicion === 1 && d.barrioAbajo) {
                barrioContextoRival.textContent = "Liderando la Copa con " + (d.ventajaAbajo || 0)
                    + " pts de ventaja sobre " + d.barrioAbajo + " (#2).";
            } else if (d.barrioArriba) {
                barrioContextoRival.textContent = "A " + (d.diferenciaArriba || 0)
                    + " pts de alcanzar a " + d.barrioArriba + " (#" + (d.posicion - 1) + ").";
            } else {
                barrioContextoRival.textContent = "Semana en curso: " + (d.etiquetaSemana || "");
            }

            const pct = Math.max(0, Math.min(100, d.porcentajeAporte || 0));
            barrioMiPct.textContent = pct + "%";
            barrioMiAporteTexto.textContent = (d.miAporte || 0) + " puntos aportados esta semana";
            barrioMiAporteBarra.style.width = pct + "%";

            const top = Array.isArray(d.topJugadores) ? d.topJugadores : [];
            barrioJugadoresLista.textContent = "";
            barrioJugadoresVacio.classList.toggle("hidden", top.length > 0);
            for (const j of top) {
                barrioJugadoresLista.appendChild(crearFilaJugadorCopa(j, true));
            }
            barrioLoading.classList.add("hidden");
            barrioDatos.classList.remove("hidden");
        } catch (_) {
            barrioLoading.classList.add("hidden");
            barrioErrorTexto.textContent = "Error de red al cargar los datos de tu barrio. Intentá de nuevo.";
            barrioErrorCard.classList.remove("hidden");
        }
    }

    async function compartirInvitacionBarrio() {
        const nombreBarrio = (sesion && sesion.barrio) ? sesion.barrio : "mi barrio";
        const texto = "¡Sumate a Liga de Barrios y representemos a " + nombreBarrio + "! " + window.location.origin;

        try {
            if (navigator.share) {
                await navigator.share({
                    title: "Liga de Barrios · " + nombreBarrio,
                    text: "¡Sumate a representar a " + nombreBarrio + " en la Copa semanal!",
                    url: window.location.origin
                });
                return;
            }
            if (navigator.clipboard && navigator.clipboard.writeText) {
                await navigator.clipboard.writeText(texto);
                setAlert(barrioShareMsg, "Invitación copiada al portapapeles para compartir con tus vecinos.", "ok");
                return;
            }
        } catch (_) {
            // Usuario cancelo o no hay permisos
        }
        setAlert(barrioShareMsg, "Compartí este enlace con tus vecinos: " + window.location.origin, "info");
    }

    async function cargarPerfil() {
        if (!sesion) return;
        consultarHealth();

        if (sesion.rol === "INVITADO") {
            perfilNuevoCard.classList.add("hidden");
            perfilPartidas.textContent = "Sin historial guardado";
            perfilEstadoCuenta.textContent = "Creá una cuenta desde el inicio de sesión para acumular puntos e insignias.";
            return;
        }

        perfilEstadoCuenta.textContent = "Tu progreso y tu escudo se guardan en el servidor.";
        try {
            const [resSemana, resPart, resProg] = await Promise.all([
                enviarComando("copa", "mi_semana"),
                enviarComando("reporte", "partidas"),
                enviarComando("reporte", "progreso")
            ]);

            if (resSemana.data.ok) {
                const s = JSON.parse(resSemana.data.mensaje || "{}");
                perfilStatSemana.textContent = String(s.puntosSemana || 0);
            }
            if (resPart.data.ok) {
                const m = /(\d+)\s+partidas/i.exec(resPart.data.mensaje || "");
                const cantPartidas = m ? parseInt(m[1], 10) : 0;
                perfilStatPartidas.textContent = String(cantPartidas);

                // Estado E3: bienvenida para jugador nuevo sin partidas aún
                if (cantPartidas === 0) {
                    const nombreBarrio = sesion.barrio ? sesion.barrio : "tu barrio";
                    perfilNuevoDesc.textContent = "Jugá tu primera ronda para sumar puntos para "
                        + nombreBarrio + " y empezar a desbloquear insignias.";
                    perfilNuevoCard.classList.remove("hidden");
                } else {
                    perfilNuevoCard.classList.add("hidden");
                }
            }
            if (resProg.data.ok) {
                const lista = JSON.parse(resProg.data.mensaje || "[]");
                ultimoProgresoCategorias = Array.isArray(lista) && lista.length > 0 ? lista : crearProgresoVacio();

                let totalNiveles = 0;
                perfilInsigniasGrid.textContent = "";
                for (const item of ultimoProgresoCategorias) {
                    totalNiveles += (item.nivelActual || 0);
                    const card = document.createElement("div");
                    card.className = "badge-card" + (item.nivelActual === 0 ? " is-locked" : "");

                    const iconWrap = document.createElement("div");
                    iconWrap.className = "badge-cat-icon";
                    iconWrap.appendChild(crearIconoCategoriaSvg(item.categoria));

                    const title = document.createElement("strong");
                    title.textContent = item.nombre;

                    const pill = document.createElement("span");
                    pill.className = "pill " + (item.nivelActual > 0 ? "pill-success" : "pill-muted");
                    pill.textContent = item.nivelActual > 0
                        ? "Nivel " + item.nivelActual
                        : item.aciertosTotales + "/10";

                    card.appendChild(iconWrap);
                    card.appendChild(title);
                    card.appendChild(pill);
                    perfilInsigniasGrid.appendChild(card);
                }
                const maxNiveles = ultimoProgresoCategorias.length * 3;
                perfilStatInsignias.textContent = String(totalNiveles);
                perfilInsigniasResumen.textContent = totalNiveles + " de " + maxNiveles + " niveles desbloqueados";
            }
        } catch (_) {
            perfilEstadoCuenta.textContent = "No se pudo actualizar tu resumen personal.";
        }
    }

    // ===================== EDITAR PERFIL (D2) =====================

    function renderizarSelectorAvatares() {
        montarAvatar(editarAvatarPreview, avatarSeleccionadoEdicion, 72);
        editarAvatarGrid.textContent = "";
        for (const av of AVATARES_CATALOGO) {
            const seleccionado = av.clave === avatarSeleccionadoEdicion;
            const btn = document.createElement("button");
            btn.type = "button";
            btn.className = "avatar-option-btn" + (seleccionado ? " is-selected" : "");
            btn.setAttribute("role", "radio");
            btn.setAttribute("aria-checked", seleccionado ? "true" : "false");

            const circle = document.createElement("span");
            circle.className = "avatar-circle avatar-sm";
            circle.appendChild(crearAvatarSvg(av.clave, 36));

            const lbl = document.createElement("span");
            lbl.textContent = av.nombre;

            btn.appendChild(circle);
            btn.appendChild(lbl);
            btn.addEventListener("click", () => {
                avatarSeleccionadoEdicion = av.clave;
                renderizarSelectorAvatares();
            });
            editarAvatarGrid.appendChild(btn);
        }
    }

    function abrirEditarPerfil() {
        if (!sesion || sesion.rol === "INVITADO") return;
        perfilFeedback.classList.add("hidden");
        avatarSeleccionadoEdicion = sesion.avatar || "clasico";
        editarNombre.value = sesion.nombreVisible || sesion.usuario;
        editarUsername.value = "@" + sesion.usuario;
        montarEscudo(editarBarrioEscudo, sesion.escudo || null, 24);
        editarBarrioNombre.textContent = sesion.barrio || "Sin barrio asignado";
        setFieldError(editarNombre, editarNombreErr, null);
        editarMensaje.classList.add("hidden");
        renderizarSelectorAvatares();
        mostrarPantalla("editar-perfil");
    }

    async function guardarEdicionPerfil() {
        const nombreRaw = editarNombre.value.trim();
        if (nombreRaw && (nombreRaw.length < 2 || nombreRaw.length > 40)) {
            setFieldError(editarNombre, editarNombreErr, "El nombre visible debe tener entre 2 y 40 caracteres.");
            return;
        }
        if (nombreRaw.includes("|")) {
            setFieldError(editarNombre, editarNombreErr, "El nombre visible no puede contener el carácter '|'.");
            return;
        }
        setFieldError(editarNombre, editarNombreErr, null);
        editarMensaje.classList.add("hidden");
        btnEditarGuardar.disabled = true;
        btnEditarGuardar.textContent = "Guardando...";

        try {
            const { status, data } = await enviarComando("auth", "editar_perfil", {
                nombre_visible: nombreRaw,
                avatar: avatarSeleccionadoEdicion
            });
            if (status === 401) return;
            if (!data.ok) {
                setAlert(editarMensaje, data.mensaje || "No se pudo actualizar tu perfil.", "error");
                return;
            }
            const campos = parsearCamposPipe(data.mensaje);
            guardarSesion({
                ...sesion,
                nombreVisible: campos.nombrevisible || nombreRaw || sesion.usuario,
                avatar: campos.avatar || avatarSeleccionadoEdicion
            });
            tabActiva = "perfil";
            renderizarEstadoSesion();
            setAlert(perfilFeedback, "Perfil actualizado correctamente.", "ok");
        } catch (_) {
            setAlert(editarMensaje, "Error de red al guardar los cambios.", "error");
        } finally {
            btnEditarGuardar.disabled = false;
            btnEditarGuardar.textContent = "Guardar cambios";
        }
    }

    // ===================== MIS INSIGNIAS (D3 - NIVELES 1/2/3 POR CATEGORÍA) =====================

    async function abrirMisInsignias() {
        if (!sesion || sesion.rol === "INVITADO") return;
        mostrarPantalla("insignias");
        renderizarDetalleInsignias(ultimoProgresoCategorias);

        try {
            const { status, data } = await enviarComando("reporte", "progreso");
            if (status === 401) return;
            if (data.ok) {
                const parsed = JSON.parse(data.mensaje || "[]");
                if (Array.isArray(parsed) && parsed.length > 0) {
                    ultimoProgresoCategorias = parsed;
                    renderizarDetalleInsignias(ultimoProgresoCategorias);
                }
            }
        } catch (_) {
            // Mantiene el ultimo estado conocido
        }
    }

    function renderizarDetalleInsignias(listaProgreso) {
        const datos = (Array.isArray(listaProgreso) && listaProgreso.length > 0)
            ? listaProgreso
            : crearProgresoVacio();

        insObtenidasLista.textContent = "";
        insPendientesLista.textContent = "";

        let nivelesDesbloqueados = 0;
        let totalAciertos = 0;
        const maxNiveles = datos.length * 3;
        let categoriasConInsignia = 0;

        for (const item of datos) {
            const nivel = item.nivelActual || 0;
            const aciertos = item.aciertosTotales || 0;
            const objetivo = item.proximoObjetivo || 10;
            nivelesDesbloqueados += nivel;
            totalAciertos += aciertos;

            // Si tiene nivel >= 1, mostrar su insignia más alta en OBTENIDAS
            if (nivel > 0) {
                categoriasConInsignia++;
                const cardObt = document.createElement("article");
                cardObt.className = "badge-detail-card";

                const left = document.createElement("div");
                left.className = "badge-detail-left";
                const iconWrap = document.createElement("div");
                iconWrap.className = "badge-cat-icon";
                iconWrap.appendChild(crearIconoCategoriaSvg(item.categoria));

                const info = document.createElement("div");
                info.className = "stack-xs";
                const titulo = document.createElement("span");
                titulo.className = "title-md";
                titulo.textContent = item.insigniaActual || (item.nombre + " " + nivel);
                const sub = document.createElement("span");
                sub.className = "body-sm muted";
                sub.textContent = aciertos + " aciertos acumulados · Dificultad " + item.dificultadActual;
                info.appendChild(titulo);
                info.appendChild(sub);

                left.appendChild(iconWrap);
                left.appendChild(info);

                const pill = document.createElement("span");
                pill.className = "pill pill-success";
                pill.textContent = "Nivel " + nivel;

                cardObt.appendChild(left);
                cardObt.appendChild(pill);
                insObtenidasLista.appendChild(cardObt);
            }

            // Tarjeta de progresión completa (Nv. 1 / Nv. 2 / Nv. 3) para las 6 categorías
            const cardProg = document.createElement("article");
            cardProg.className = "level-card";

            const topRow = document.createElement("div");
            topRow.className = "table-header-row";

            const leftProg = document.createElement("div");
            leftProg.className = "badge-detail-left";
            const iconProg = document.createElement("div");
            iconProg.className = "badge-cat-icon";
            iconProg.appendChild(crearIconoCategoriaSvg(item.categoria));

            const infoProg = document.createElement("div");
            infoProg.className = "stack-xs";
            const nom = document.createElement("span");
            nom.className = "title-md";
            nom.textContent = item.nombre;
            const metaTxt = document.createElement("span");
            metaTxt.className = "body-sm muted tabular";
            metaTxt.textContent = nivel >= 3
                ? aciertos + " aciertos · Nivel máximo alcanzado"
                : aciertos + " / " + objetivo + " aciertos para Nivel " + (nivel + 1);
            infoProg.appendChild(nom);
            infoProg.appendChild(metaTxt);
            leftProg.appendChild(iconProg);
            leftProg.appendChild(infoProg);

            const btnJugarCat = document.createElement("button");
            btnJugarCat.type = "button";
            btnJugarCat.className = "link-btn link-sm";
            btnJugarCat.textContent = "Jugar";
            btnJugarCat.addEventListener("click", () => iniciarPartida("categoria", item.categoria));

            topRow.appendChild(leftProg);
            topRow.appendChild(btnJugarCat);

            const track = document.createElement("div");
            track.className = "progress-track";
            const fill = document.createElement("div");
            fill.className = "progress-fill";
            fill.style.width = calcularPorcentajeNivel(aciertos, nivel, objetivo) + "%";
            track.appendChild(fill);

            const pillsRow = document.createElement("div");
            pillsRow.className = "level-pills-row";
            const umbrales = [
                { nv: 1, req: 10 },
                { nv: 2, req: 25 },
                { nv: 3, req: 50 }
            ];
            for (const u of umbrales) {
                const sp = document.createElement("span");
                const desb = nivel >= u.nv;
                sp.className = "level-step-pill" + (desb ? " is-unlocked" : "");
                sp.textContent = (desb ? "✓ " : "") + "Nv. " + u.nv + " (" + u.req + ")";
                pillsRow.appendChild(sp);
            }

            cardProg.appendChild(topRow);
            cardProg.appendChild(track);
            cardProg.appendChild(pillsRow);
            insPendientesLista.appendChild(cardProg);
        }

        const pctTotal = Math.round((nivelesDesbloqueados / Math.max(1, maxNiveles)) * 100);
        insProgresoPill.textContent = nivelesDesbloqueados + " / " + maxNiveles;
        insTotalTexto.textContent = totalAciertos + (totalAciertos === 1 ? " acierto acumulado" : " aciertos acumulados");
        insProgresoBarra.style.width = pctTotal + "%";

        insObtenidasVacio.classList.toggle("hidden", categoriasConInsignia > 0);
        insTodasCompletas.classList.toggle("hidden", nivelesDesbloqueados < maxNiveles);
    }

    // ===================== FLUJO DE JUEGO (B2 -> B3/B4 -> B5 -> B6/B7) =====================

    function parsearBloquePregunta(texto) {
        const lineas = (texto || "").replace(/\r/g, "").split("\n");
        let categoria = "PREGUNTA";
        let enunciado = "";
        const opciones = ["", "", "", ""];
        let vioPregunta = false;

        for (const raw of lineas) {
            const linea = raw.trim();
            if (!linea) continue;

            const idxPreg = linea.toLowerCase().indexOf("pregunta:");
            if (idxPreg >= 0) {
                vioPregunta = true;
                const catRaw = idxPreg > 0
                    ? linea.slice(0, idxPreg).trim().replace(/^\[|\]$/g, "")
                    : "PREGUNTA";
                categoria = (catRaw || "PREGUNTA").toUpperCase();
                enunciado = linea.slice(idxPreg + "pregunta:".length).trim();
            } else if (vioPregunta && /^[1-4]\)/.test(linea)) {
                const num = parseInt(linea[0], 10) - 1;
                opciones[num] = linea.slice(2).trim();
            }
        }
        return { categoria, enunciado, opciones };
    }

    function actualizarBarraProgreso() {
        const actual = Math.min(partida.indiceActual, partida.totalPreguntas);
        juegoProgresoTexto.textContent = "Pregunta " + actual + " de " + partida.totalPreguntas;
        const pct = Math.max(5, Math.min(100, Math.round((actual / partida.totalPreguntas) * 100)));
        juegoProgresoBarra.style.width = pct + "%";
        const track = juegoProgresoBarra.parentElement;
        if (track) {
            track.setAttribute("aria-valuenow", String(pct));
        }
    }

    function renderizarPreguntaActiva(textoServidor) {
        const parsed = parsearBloquePregunta(textoServidor);
        partida.opcionesTexto = parsed.opciones;
        partida.esperandoContinuar = false;
        partida.siguientePaso = null;

        juegoError.classList.add("hidden");
        juegoEnviando.classList.add("hidden");
        btnContinuar.classList.add("hidden");

        actualizarBarraProgreso();
        juegoCategoria.textContent = parsed.categoria;
        juegoEnunciado.textContent = parsed.enunciado || "Pregunta";

        const catNombre = partida.categoria
            ? ((CATEGORIAS_META[partida.categoria] && CATEGORIAS_META[partida.categoria].nombre) || partida.categoria)
            : null;
        const modoLabel = partida.modo === "examen"
            ? "Modo Examen"
            : partida.modo === "categoria" && catNombre
                ? catNombre
                : "Modo Clásico";
        const esInvitado = sesion && sesion.rol === "INVITADO";
        montarEscudo(juegoEscudoSlot, esInvitado ? null : (sesion && sesion.escudo), 22);
        if (!esInvitado && sesion && sesion.barrio) {
            juegoFooterTexto.textContent = "Jugás por " + sesion.barrio + " · " + modoLabel;
        } else {
            const invLabel = esInvitado ? " · Invitado" : "";
            juegoFooterTexto.textContent = modoLabel + invLabel + " · Liga de Barrios";
        }

        optionBtns.forEach((btn, i) => {
            btn.disabled = false;
            btn.className = "answer-option";
            btn.querySelector(".answer-text").textContent = parsed.opciones[i] || ("Opción " + (i + 1));
            btn.querySelector(".answer-status").textContent = "";
        });

        mostrarPantalla("partida");
    }

    function crearIconoEstado(tipo) {
        const svgNS = "http://www.w3.org/2000/svg";
        const svg = document.createElementNS(svgNS, "svg");
        svg.setAttribute("viewBox", "0 0 24 24");
        svg.setAttribute("width", "18");
        svg.setAttribute("height", "18");
        svg.setAttribute("fill", "none");
        svg.setAttribute("stroke", "currentColor");
        svg.setAttribute("stroke-width", "2.3");
        svg.setAttribute("stroke-linecap", "round");
        svg.setAttribute("stroke-linejoin", "round");

        const circle = document.createElementNS(svgNS, "circle");
        circle.setAttribute("cx", "12");
        circle.setAttribute("cy", "12");
        circle.setAttribute("r", "9");
        svg.appendChild(circle);

        if (tipo === "ok") {
            const poly = document.createElementNS(svgNS, "polyline");
            poly.setAttribute("points", "8.5 12.2 11 14.7 15.8 9.6");
            svg.appendChild(poly);
        } else {
            const l1 = document.createElementNS(svgNS, "line");
            l1.setAttribute("x1", "9"); l1.setAttribute("y1", "9");
            l1.setAttribute("x2", "15"); l1.setAttribute("y2", "15");
            const l2 = document.createElementNS(svgNS, "line");
            l2.setAttribute("x1", "15"); l2.setAttribute("y1", "9");
            l2.setAttribute("x2", "9"); l2.setAttribute("y2", "15");
            svg.appendChild(l1);
            svg.appendChild(l2);
        }
        return svg;
    }

    function renderizarFeedbackRespuesta(opcionElegidaNum, mensajeServidor) {
        const esCorrecta = mensajeServidor.includes("¡Correcto!");
        let textoCorrectaReal = null;
        if (!esCorrecta) {
            const m = /La correcta era:\s*(.+)/i.exec(mensajeServidor);
            if (m) {
                textoCorrectaReal = m[1].trim();
            }
        }

        const idxElegido = opcionElegidaNum - 1;
        optionBtns.forEach((btn, idx) => {
            btn.disabled = true;
            const statusEl = btn.querySelector(".answer-status");
            statusEl.textContent = "";
            const textoOpcion = (partida.opcionesTexto[idx] || "").trim();

            if (esCorrecta && idx === idxElegido) {
                btn.className = "answer-option is-resolved is-correct";
                statusEl.appendChild(crearIconoEstado("ok"));
                const lbl = document.createElement("span");
                lbl.textContent = "¡Respuesta correcta!";
                statusEl.appendChild(lbl);
            } else if (!esCorrecta && idx === idxElegido) {
                btn.className = "answer-option is-resolved is-incorrect";
                statusEl.appendChild(crearIconoEstado("error"));
                const lbl = document.createElement("span");
                lbl.textContent = "Incorrecta";
                statusEl.appendChild(lbl);
            } else if (!esCorrecta && textoCorrectaReal
                && textoOpcion.toLowerCase() === textoCorrectaReal.toLowerCase()) {
                btn.className = "answer-option is-resolved is-correct";
                statusEl.appendChild(crearIconoEstado("ok"));
                const lbl = document.createElement("span");
                lbl.textContent = "Respuesta correcta";
                statusEl.appendChild(lbl);
            } else {
                btn.className = "answer-option is-dimmed";
            }
        });

        const idxFin = mensajeServidor.toLowerCase().indexOf("juego terminado");
        if (idxFin >= 0) {
            partida.siguientePaso = {
                tipo: "fin",
                mensaje: mensajeServidor.slice(idxFin).trim()
            };
            btnContinuar.textContent = "Ver resultado";
        } else if (mensajeServidor.toLowerCase().includes("pregunta:")) {
            partida.siguientePaso = {
                tipo: "pregunta",
                mensaje: mensajeServidor
            };
            btnContinuar.textContent = "Continuar";
        } else {
            partida.siguientePaso = {
                tipo: "inicio",
                mensaje: mensajeServidor
            };
            btnContinuar.textContent = "Volver al inicio";
        }

        partida.esperandoContinuar = true;
        btnContinuar.classList.remove("hidden");
    }

    function renderizarResultadoFinal(textoFin) {
        partida.activa = false;
        partida.esperandoContinuar = false;
        partida.siguientePaso = null;

        // Ejemplo real: "Juego terminado. Alexis | clasico | 40 pts | 4/5 aciertos | insignias: historia, arte"
        const esInvitado = textoFin.toLowerCase().includes("modo invitado")
            || (sesion && sesion.rol === "INVITADO");

        const mAciertos = /(\d+)\s*\/\s*(\d+)\s*aciertos/i.exec(textoFin);
        const aciertos = mAciertos ? mAciertos[1] : "0";
        const total = mAciertos ? mAciertos[2] : String(partida.totalPreguntas);

        const mPts = /(\d+)\s*pts/i.exec(textoFin);
        const puntos = mPts ? mPts[1] : "0";

        const mSubida = /subidaNivel=([^|]+)/i.exec(textoFin);
        const subidaNivelTexto = mSubida ? mSubida[1].trim() : "";

        const textoSinSubida = textoFin.replace(/\|\s*subidaNivel=[^|]+/gi, "").trim();
        const mIns = /insignias:\s*(.+)$/i.exec(textoSinSubida);
        const insigniasLista = mIns ? mIns[1].trim() : "";

        const aprobo = /\bAPROBADO\b/.test(textoFin);
        const desaprobo = /\bDESAPROBADO\b/.test(textoFin);

        const nombreCatRes = partida.categoria
            ? ((CATEGORIAS_META[partida.categoria] && CATEGORIAS_META[partida.categoria].nombre) || partida.categoria)
            : null;
        const modoResTexto = partida.modo === "examen"
            ? "Modo Examen"
            : partida.modo === "categoria" && nombreCatRes
                ? "Categoría " + nombreCatRes
                : "Modo Clásico";

        resTitulo.textContent = "¡BIEN JUGADO, " + (sesion ? (sesion.nombreVisible || sesion.usuario).toUpperCase() : "") + "!";
        resAciertos.textContent = aciertos + " de " + total;
        resPuntos.textContent = puntos + " puntos personales";

        if (aprobo) {
            resExamenPill.textContent = "MODO EXAMEN · APROBADO";
            resExamenPill.className = "pill pill-success";
        } else if (desaprobo) {
            resExamenPill.textContent = "MODO EXAMEN · DESAPROBADO";
            resExamenPill.className = "pill pill-error";
        } else {
            resExamenPill.className = "pill hidden";
        }

        montarEscudo(resEscudoSlot, esInvitado ? null : (sesion && sesion.escudo), 34);
        if (esInvitado) {
            resEstadoTitulo.textContent = "JUGASTE COMO INVITADO";
            resEstadoSub.textContent = "Esta partida no se guarda en el historial ni acumula insignias";
            btnResRanking.textContent = "Jugar otra partida";
        } else if (sesion && sesion.barrio) {
            resEstadoTitulo.textContent = "JUGASTE POR " + sesion.barrio.toUpperCase();
            resEstadoSub.textContent = "Tu resultado de " + modoResTexto + " ya quedó guardado";
            btnResRanking.textContent = "Ver copa";
        } else {
            resEstadoTitulo.textContent = "PARTIDA REGISTRADA";
            resEstadoSub.textContent = "Tu resultado de " + modoResTexto + " ya quedó guardado";
            btnResRanking.textContent = "Ver copa";
        }

        // Destacar subida de nivel / nueva insignia (10 / 25 / 50 aciertos)
        if (!esInvitado && subidaNivelTexto) {
            resNivelTexto.textContent = subidaNivelTexto.toUpperCase();
            resNivelCard.classList.remove("hidden");
        } else {
            resNivelCard.classList.add("hidden");
        }

        // B6 (con insignia clásica) vs B7 (sin insignia)
        if (!esInvitado && insigniasLista && !insigniasLista.toLowerCase().includes("sin insignias")) {
            resInsigniasTexto.textContent = insigniasLista.toUpperCase();
            resInsigniaCard.classList.remove("hidden");
        } else {
            resInsigniaCard.classList.add("hidden");
        }

        mostrarPantalla("resultado");
    }

    async function iniciarPartida(modo, categoriaElegida) {
        homeError.classList.add("hidden");
        try {
            const params = { modo };
            if (modo === "categoria" && categoriaElegida) {
                params.categoria = categoriaElegida;
            }
            const { data } = await enviarComando("juego", "iniciar", params);
            if (!data.ok) {
                setAlert(homeError, data.mensaje || "No se pudo iniciar la partida.", "error");
                return;
            }
            if (!data.mensaje || !data.mensaje.toLowerCase().includes("pregunta:")) {
                setAlert(homeError, data.mensaje || "No hay preguntas disponibles.", "error");
                return;
            }

            partida.activa = true;
            partida.modo = modo;
            partida.categoria = categoriaElegida || null;
            partida.indiceActual = 1;
            partida.totalPreguntas = modo === "clasico" ? CATEGORIAS_CONOCIDAS.length : 5;
            renderizarPreguntaActiva(data.mensaje);
        } catch (_) {
            setAlert(homeError, "Error de red al iniciar la partida.", "error");
        }
    }

    async function responderOpcion(opcionNum) {
        if (!partida.activa || partida.esperandoContinuar) return;
        juegoError.classList.add("hidden");
        partida.ultimaOpcionPendiente = opcionNum;

        const esUltimaPregunta = partida.indiceActual >= partida.totalPreguntas;
        juegoEnviandoTexto.textContent = esUltimaPregunta ? "Guardando resultado..." : "Enviando respuesta...";
        juegoEnviando.classList.remove("hidden");

        optionBtns.forEach((b, idx) => {
            b.disabled = true;
            b.classList.toggle("is-sending", idx === opcionNum - 1);
        });

        try {
            const { status, data } = await enviarComando("juego", "responder", { respuesta: String(opcionNum) });
            juegoEnviando.classList.add("hidden");
            if (status === 401) return;
            if (!data.ok) {
                setAlert(juegoError, data.mensaje || "No se pudo registrar la respuesta.", "error");
                optionBtns.forEach((b) => {
                    b.disabled = false;
                    b.classList.remove("is-sending");
                });
                return;
            }
            partida.ultimaOpcionPendiente = null;
            renderizarFeedbackRespuesta(opcionNum, data.mensaje || "");
        } catch (_) {
            juegoEnviando.classList.add("hidden");
            optionBtns.forEach((b) => b.classList.remove("is-sending"));

            if (esUltimaPregunta) {
                abrirResultadoNoConfirmado();
            } else {
                setAlert(juegoError, "Error de conexión al enviar tu respuesta. Intentá de nuevo.", "error");
                optionBtns.forEach((b) => { b.disabled = false; });
            }
        }
    }

    function abrirResultadoNoConfirmado() {
        e8Mensaje.classList.add("hidden");
        btnE8Verificar.disabled = false;
        btnE8Verificar.textContent = "Verificar resultado";
        mostrarPantalla("resultado-pendiente");
    }

    async function verificarResultadoPendiente() {
        e8Mensaje.classList.add("hidden");
        btnE8Verificar.disabled = true;
        btnE8Verificar.textContent = "Verificando con el servidor...";

        try {
            const { status, data } = await enviarComando("juego", "ultimo_resultado");
            if (status === 401) return;
            if (!data.ok) {
                setAlert(e8Mensaje, data.mensaje || "No pudimos consultar el estado de tu partida.", "error");
                return;
            }
            const estado = JSON.parse(data.mensaje || "{}");
            if (estado.confirmada && estado.textoFin) {
                partida.ultimaOpcionPendiente = null;
                renderizarResultadoFinal(estado.textoFin);
                return;
            }
            if (estado.enCurso && partida.ultimaOpcionPendiente != null) {
                // La ultima respuesta nunca llego al servidor: la reenviamos automaticamente
                const resp = await enviarComando("juego", "responder", {
                    respuesta: String(partida.ultimaOpcionPendiente)
                });
                if (resp.status === 401) return;
                if (resp.data.ok) {
                    const msg = resp.data.mensaje || "";
                    partida.ultimaOpcionPendiente = null;
                    const idxFin = msg.toLowerCase().indexOf("juego terminado");
                    if (idxFin >= 0) {
                        renderizarResultadoFinal(msg.slice(idxFin).trim());
                    } else if (msg.toLowerCase().includes("pregunta:")) {
                        partida.indiceActual++;
                        renderizarPreguntaActiva(msg);
                    } else {
                        mostrarPantalla("app");
                        activarTab("inicio");
                    }
                    return;
                }
            }
            setAlert(e8Mensaje, "No encontramos una partida pendiente para confirmar. Revisá tu resumen en Inicio o Copa.", "info");
        } catch (_) {
            setAlert(e8Mensaje, "Seguimos sin conexión con el servidor. Intentá de nuevo en unos segundos.", "error");
        } finally {
            btnE8Verificar.disabled = false;
            btnE8Verificar.textContent = "Verificar resultado";
        }
    }

    function avanzarTrasFeedback() {
        if (!partida.siguientePaso) return;
        const paso = partida.siguientePaso;
        if (paso.tipo === "pregunta") {
            partida.indiceActual++;
            if (partida.indiceActual > partida.totalPreguntas) {
                partida.totalPreguntas = partida.indiceActual;
            }
            renderizarPreguntaActiva(paso.mensaje);
        } else if (paso.tipo === "fin") {
            renderizarResultadoFinal(paso.mensaje);
        } else {
            partida.activa = false;
            mostrarPantalla("app");
            activarTab("inicio");
        }
    }

    async function confirmarAbandonoPartida() {
        modalAbandono.classList.add("hidden");
        try {
            await enviarComando("juego", "terminar");
        } catch (_) {
            // Si hay error de red, igualmente vuelve a Inicio
        }
        partida.activa = false;
        partida.esperandoContinuar = false;
        partida.siguientePaso = null;
        mostrarPantalla("app");
        activarTab("inicio");
    }

    // ===================== AUTH (A1 / A2 / E9 / INVITADO) =====================

    async function ejecutarLogin(inputUser, errUser, inputPass, errPass, alertEl, submitBtn, textoDefault) {
        const username = inputUser.value.trim();
        const password = inputPass.value;

        const eUser = validarUsernameCliente(username, false);
        const ePass = validarPasswordCliente(password, false);
        setFieldError(inputUser, errUser, eUser);
        setFieldError(inputPass, errPass, ePass);
        if (eUser || ePass) {
            alertEl.classList.add("hidden");
            return;
        }

        inputPass.value = ""; // Nunca retener contraseña en el DOM
        submitBtn.disabled = true;
        submitBtn.textContent = "Ingresando...";
        alertEl.classList.add("hidden");

        try {
            const { data } = await enviarComando("auth", "login", { username, password });
            if (!data.ok) {
                setAlert(alertEl, data.mensaje || "No se pudo iniciar sesión.", "error");
                return;
            }
            procesarAuthOk(data.mensaje);
        } catch (_) {
            setAlert(alertEl, "Error de red al conectar con el servidor.", "error");
        } finally {
            submitBtn.disabled = false;
            submitBtn.textContent = textoDefault;
        }
    }

    async function ejecutarRegistro() {
        const username = regUsuario.value.trim();
        const password = regPassword.value;

        const eUser = validarUsernameCliente(username, true);
        const ePass = validarPasswordCliente(password, true);
        setFieldError(regUsuario, regUsuarioErr, eUser);
        setFieldError(regPassword, regPasswordErr, ePass);
        actualizarChecklistRegistro();
        if (eUser || ePass) {
            regMensaje.classList.add("hidden");
            return;
        }

        regPassword.value = ""; // Nunca retener contraseña en el DOM
        btnRegSubmit.disabled = true;
        btnRegSubmit.textContent = "Creando cuenta...";
        regMensaje.classList.add("hidden");

        try {
            const { data } = await enviarComando("auth", "registro", { username, password });
            if (!data.ok) {
                setAlert(regMensaje, data.mensaje || "No se pudo crear la cuenta.", "error");
                return;
            }
            procesarAuthOk(data.mensaje);
        } catch (_) {
            setAlert(regMensaje, "Error de red al conectar con el servidor.", "error");
        } finally {
            btnRegSubmit.disabled = false;
            btnRegSubmit.textContent = "Crear cuenta";
            actualizarChecklistRegistro();
        }
    }

    async function entrarInvitado() {
        const nombre = authInvitado.value.trim();
        if (nombre && (nombre.length < 2 || nombre.length > 40)) {
            setFieldError(authInvitado, invitadoErr, "El apodo debe tener entre 2 y 40 caracteres.");
            return;
        }
        setFieldError(authInvitado, invitadoErr, null);
        btnInvitado.disabled = true;
        btnInvitado.textContent = "Ingresando...";
        loginMensaje.classList.add("hidden");

        try {
            const params = nombre ? { nombre } : undefined;
            const { data } = await enviarComando("auth", "invitado", params);
            if (!data.ok) {
                setAlert(loginMensaje, data.mensaje || "No se pudo ingresar como invitado.", "error");
                return;
            }
            procesarAuthOk(data.mensaje);
        } catch (_) {
            setAlert(loginMensaje, "Error de red al conectar con el servidor.", "error");
        } finally {
            btnInvitado.disabled = false;
            btnInvitado.textContent = "Entrar como invitado";
        }
    }

    function procesarAuthOk(mensaje) {
        const campos = parsearCamposPipe(mensaje);
        const usuario = campos.usuario || "Jugador";
        const rol = (campos.rol || "INVITADO").toUpperCase();
        ultimoUsuarioConocido = usuario;

        guardarSesion({
            usuario,
            rol,
            token: campos.token || "",
            nombreVisible: campos.nombrevisible || usuario,
            avatar: campos.avatar || "clasico",
            barrioId: campos.barrioid ? parseInt(campos.barrioid, 10) : null,
            barrio: campos.barrio || null,
            escudo: campos.escudo || null
        });

        loginMensaje.classList.add("hidden");
        regMensaje.classList.add("hidden");
        reloginMensaje.classList.add("hidden");
        panelInvitado.classList.add("hidden");
        tabActiva = "inicio";
        renderizarEstadoSesion();
    }

    async function cerrarSesion() {
        try {
            await enviarComando("auth", "logout");
        } catch (_) {
            // Limpia localmente aunque haya error de red
        }
        guardarSesion(null);
        partida.activa = false;
        renderizarEstadoSesion();
        setAlert(loginMensaje, "Sesión cerrada correctamente.", "info");
    }

    // ===================== ADMIN (SOLO ROL ADMIN DENTRO DE PERFIL) =====================

    function leerFormularioAdmin(incluirId) {
        const params = {
            enunciado: $("adm-enunciado").value.trim(),
            correcta: $("adm-correcta").value.trim(),
            inc1: $("adm-inc1").value.trim(),
            inc2: $("adm-inc2").value.trim(),
            inc3: $("adm-inc3").value.trim(),
            categoria: $("adm-categoria").value,
            dificultad: $("adm-dificultad").value
        };
        if (incluirId) {
            params.id = $("adm-id").value.trim();
        }
        return params;
    }

    function limpiarFormularioAdmin() {
        $("adm-id").value = "";
        $("adm-enunciado").value = "";
        $("adm-correcta").value = "";
        $("adm-inc1").value = "";
        $("adm-inc2").value = "";
        $("adm-inc3").value = "";
        $("adm-dificultad").value = "1";
    }

    // ===================== EVENTOS =====================

    btnHealthAuth.addEventListener("click", consultarHealth);
    $("btn-health-perfil").addEventListener("click", consultarHealth);

    $("form-login").addEventListener("submit", (e) => {
        e.preventDefault();
        ejecutarLogin(loginUsuario, loginUsuarioErr, loginPassword, loginPasswordErr,
            loginMensaje, btnLoginSubmit, "Iniciar sesión");
    });

    $("form-registro").addEventListener("submit", (e) => {
        e.preventDefault();
        ejecutarRegistro();
    });

    $("form-relogin").addEventListener("submit", (e) => {
        e.preventDefault();
        ejecutarLogin(reloginUsuario, reloginUsuarioErr, reloginPassword, reloginPasswordErr,
            reloginMensaje, btnReloginSubmit, "Iniciar sesión y continuar");
    });

    // Navegación entre A1, A2 y E9
    $("btn-ir-registro").addEventListener("click", () => {
        regMensaje.classList.add("hidden");
        setFieldError(regUsuario, regUsuarioErr, null);
        setFieldError(regPassword, regPasswordErr, null);
        actualizarChecklistRegistro();
        mostrarPantalla("registro");
    });

    const volverALogin = () => {
        loginMensaje.classList.add("hidden");
        setFieldError(loginUsuario, loginUsuarioErr, null);
        setFieldError(loginPassword, loginPasswordErr, null);
        mostrarPantalla("login");
    };
    $("btn-reg-volver").addEventListener("click", volverALogin);
    $("btn-ir-login").addEventListener("click", volverALogin);
    $("btn-e9-volver").addEventListener("click", volverALogin);

    // Limpieza reactiva de errores inline y checklist en vivo
    loginUsuario.addEventListener("input", () => setFieldError(loginUsuario, loginUsuarioErr, null));
    loginPassword.addEventListener("input", () => setFieldError(loginPassword, loginPasswordErr, null));
    reloginUsuario.addEventListener("input", () => setFieldError(reloginUsuario, reloginUsuarioErr, null));
    reloginPassword.addEventListener("input", () => setFieldError(reloginPassword, reloginPasswordErr, null));
    authInvitado.addEventListener("input", () => setFieldError(authInvitado, invitadoErr, null));
    regUsuario.addEventListener("input", () => {
        setFieldError(regUsuario, regUsuarioErr, null);
        actualizarChecklistRegistro();
    });
    regPassword.addEventListener("input", () => {
        setFieldError(regPassword, regPasswordErr, null);
        actualizarChecklistRegistro();
    });

    // Toggle mostrar/ocultar contraseña en todas las pantallas (A1, A2, E9)
    document.querySelectorAll(".js-toggle-pass").forEach((btn) => {
        btn.addEventListener("click", () => {
            const target = $(btn.dataset.target);
            if (!target) return;
            const visible = target.type === "text";
            target.type = visible ? "password" : "text";
            btn.setAttribute("aria-pressed", String(!visible));
            btn.setAttribute("aria-label", visible ? "Mostrar contraseña" : "Ocultar contraseña");
        });
    });

    $("btn-abrir-invitado").addEventListener("click", () => {
        panelInvitado.classList.toggle("hidden");
    });

    btnInvitado.addEventListener("click", entrarInvitado);
    $("btn-logout").addEventListener("click", cerrarSesion);

    // Eventos A5 (Elegir barrio)
    barrioBuscar.addEventListener("input", () => {
        renderizarListaBarrios(barrioBuscar.value);
    });
    const limpiarBusquedaBarrio = () => {
        barrioBuscar.value = "";
        renderizarListaBarrios("");
        barrioBuscar.focus();
    };
    btnBarrioLimpiarX.addEventListener("click", limpiarBusquedaBarrio);
    btnBarrioLimpiar.addEventListener("click", limpiarBusquedaBarrio);
    btnBarrioConfirmar.addEventListener("click", confirmarEleccionBarrio);
    btnBarrioSalir.addEventListener("click", cerrarSesion);

    document.querySelectorAll(".nav-item").forEach((btn) => {
        btn.addEventListener("click", () => activarTab(btn.dataset.nav));
    });

    $("btn-clasico").addEventListener("click", () => iniciarPartida("clasico"));
    $("btn-examen").addEventListener("click", () => iniciarPartida("examen"));
    $("btn-ir-copa").addEventListener("click", () => activarTab("copa"));
    $("btn-barrio-ir-inicio").addEventListener("click", () => activarTab("inicio"));
    $("btn-barrio-inv-jugar").addEventListener("click", () => activarTab("inicio"));
    $("btn-refrescar-barrio").addEventListener("click", cargarMiBarrio);
    btnBarrioCompartir.addEventListener("click", compartirInvitacionBarrio);

    // Eventos Copa (c1 / c2 / c3)
    btnCopaActual.addEventListener("click", () => {
        copaPeriodo = "actual";
        cargarCopa();
    });
    btnCopaAnterior.addEventListener("click", () => {
        copaPeriodo = "anterior";
        cargarCopa();
    });
    btnCopaTabBarrios.addEventListener("click", () => {
        copaVista = "barrios";
        cargarCopa();
    });
    btnCopaTabJugadores.addEventListener("click", () => {
        copaVista = "jugadores";
        cargarCopa();
    });
    btnCopaRegla.addEventListener("click", () => {
        const oculto = copaReglaBox.classList.toggle("hidden");
        btnCopaRegla.setAttribute("aria-expanded", String(!oculto));
    });
    $("btn-refrescar-ranking").addEventListener("click", cargarCopa);
    $("btn-copa-reintentar").addEventListener("click", cargarCopa);
    $("btn-barrio-reintentar").addEventListener("click", cargarMiBarrio);
    $("btn-perfil-primera-partida").addEventListener("click", () => activarTab("inicio"));
    $("btn-refrescar-perfil").addEventListener("click", cargarPerfil);

    // Eventos E8 (Resultado no confirmado)
    btnE8Verificar.addEventListener("click", verificarResultadoPendiente);
    $("btn-e8-inicio").addEventListener("click", () => {
        partida.activa = false;
        partida.ultimaOpcionPendiente = null;
        mostrarPantalla("app");
        activarTab("inicio");
    });

    // Eventos Perfil (D1 -> D2 Editar / D3 Insignias)
    btnAbrirEditarPerfil.addEventListener("click", abrirEditarPerfil);
    const volverAPerfil = () => {
        mostrarPantalla("app");
        activarTab("perfil");
    };
    $("btn-editar-volver").addEventListener("click", volverAPerfil);
    $("btn-editar-cancelar").addEventListener("click", volverAPerfil);
    $("form-editar-perfil").addEventListener("submit", (e) => {
        e.preventDefault();
        guardarEdicionPerfil();
    });
    editarNombre.addEventListener("input", () => setFieldError(editarNombre, editarNombreErr, null));

    $("btn-abrir-insignias").addEventListener("click", abrirMisInsignias);
    $("btn-insignias-volver").addEventListener("click", volverAPerfil);

    optionBtns.forEach((btn) => {
        btn.addEventListener("click", () => responderOpcion(parseInt(btn.dataset.opcion, 10)));
    });
    btnContinuar.addEventListener("click", avanzarTrasFeedback);

    // Modal de abandono (B5)
    $("btn-abrir-salir").addEventListener("click", () => {
        modalAbandono.classList.remove("hidden");
    });
    $("btn-modal-seguir").addEventListener("click", () => {
        modalAbandono.classList.add("hidden");
    });
    $("btn-modal-salir").addEventListener("click", confirmarAbandonoPartida);

    // Resultado (B6 / B7)
    btnResRanking.addEventListener("click", () => {
        if (sesion && sesion.rol === "INVITADO") {
            iniciarPartida(partida.modo, partida.categoria);
        } else {
            mostrarPantalla("app");
            activarTab("copa");
        }
    });
    $("btn-res-inicio").addEventListener("click", () => {
        mostrarPantalla("app");
        activarTab("inicio");
    });

    // Admin Preguntas y Reportes Globales
    $("btn-adm-alta").addEventListener("click", async () => {
        const { data } = await enviarComando("pregunta", "alta", leerFormularioAdmin(false));
        setAlert(admMensaje, data.mensaje || "", data.ok ? "ok" : "error");
        if (data.ok) limpiarFormularioAdmin();
    });

    $("btn-adm-editar").addEventListener("click", async () => {
        const { data } = await enviarComando("pregunta", "editar", leerFormularioAdmin(true));
        setAlert(admMensaje, data.mensaje || "", data.ok ? "ok" : "error");
        if (data.ok) limpiarFormularioAdmin();
    });

    $("btn-adm-borrar").addEventListener("click", async () => {
        const { data } = await enviarComando("pregunta", "borrar", { id: $("adm-id").value.trim() });
        setAlert(admMensaje, data.mensaje || "", data.ok ? "ok" : "error");
        if (data.ok) $("adm-id").value = "";
    });

    $("btn-adm-listar").addEventListener("click", async () => {
        admListado.textContent = "Cargando preguntas...";
        const { data } = await enviarComando("pregunta", "listar");
        admListado.textContent = data.mensaje || "Sin preguntas.";
    });

    $("btn-rep-mejores").addEventListener("click", async () => {
        admReporteSalida.textContent = "Consultando...";
        const { data } = await enviarComando("reporte", "preguntas");
        admReporteSalida.textContent = data.mensaje || "Sin datos.";
    });

    $("btn-rep-peores").addEventListener("click", async () => {
        admReporteSalida.textContent = "Consultando...";
        const { data } = await enviarComando("reporte", "peores");
        admReporteSalida.textContent = data.mensaje || "Sin datos.";
    });

    // Inicializacion: solo dispara /api/health automaticamente en Login (nunca bloqueando Inicio)
    actualizarChecklistRegistro();
    renderizarEstadoSesion();
    if (!sesion) {
        consultarHealth();
    }
})();
