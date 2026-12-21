using System;
using System.Collections.Generic;
using System.Drawing;
using System.IO;
using System.Net.Security;
using System.Net.Sockets;
using System.Security.Authentication;
using System.Security.Cryptography.X509Certificates;
using System.Text;
using System.Text.Json;
using System.Text.Json.Serialization;
using System.Text.RegularExpressions;
using System.Threading.Tasks;
using System.Windows.Forms;

namespace aplicacionSockets
{
    public partial class Form1 : Form
    {
        private static readonly JsonSerializerOptions JsonOpciones = new()
        {
            PropertyNameCaseInsensitive = true
        };

        private static readonly Regex RegexPasswordJson = new("\"password\"\\s*:\\s*\"(?:\\\\.|[^\"\\\\])*\"", RegexOptions.IgnoreCase | RegexOptions.Compiled);
        private static readonly Regex RegexPasswordTexto = new("(password=)([^/!\\s]+)", RegexOptions.IgnoreCase | RegexOptions.Compiled);

        private sealed class RequestComando
        {
            [JsonPropertyName("recurso")]
            public string Recurso { get; set; } = "";

            [JsonPropertyName("accion")]
            public string Accion { get; set; } = "";

            [JsonPropertyName("parametros")]
            [JsonIgnore(Condition = JsonIgnoreCondition.WhenWritingNull)]
            public Dictionary<string, string>? Parametros { get; set; }
        }

        private sealed class RequestDesconexion
        {
            [JsonPropertyName("accion")]
            public string Accion { get; set; } = "salir";
        }

        private sealed class RespuestaServidor
        {
            [JsonPropertyName("ok")]
            public bool Ok { get; set; }

            [JsonPropertyName("tipo")]
            public string? Tipo { get; set; }

            [JsonPropertyName("codigo")]
            public string? Codigo { get; set; }

            [JsonPropertyName("recurso")]
            public string? Recurso { get; set; }

            [JsonPropertyName("accion")]
            public string? Accion { get; set; }

            [JsonPropertyName("mensaje")]
            public string? Mensaje { get; set; }
        }

        private TcpClient? cliente;
        private Stream? stream;
        private StreamReader? reader;
        private bool conectado = false;
        private bool usandoTlsActivo = false;

        private string? usuarioActual;
        private string? rolActual;
        private string? tokenActual;

        private readonly Color bgVentana = Color.FromArgb(241, 245, 249);
        private readonly Color bgHeader = Color.FromArgb(15, 23, 42);
        private readonly Color bgCard = Color.White;
        private readonly Color colorPrimario = Color.FromArgb(79, 70, 229);
        private readonly Color colorCian = Color.FromArgb(14, 116, 144);
        private readonly Color colorAmbar = Color.FromArgb(180, 83, 9);
        private readonly Color colorVerde = Color.FromArgb(16, 185, 129);
        private readonly Color colorRojo = Color.FromArgb(220, 38, 38);
        private readonly Color colorTexto = Color.FromArgb(30, 41, 59);
        private readonly Color colorSuave = Color.FromArgb(100, 116, 139);

        private TextBox txtHost = null!;
        private TextBox txtPuerto = null!;
        private CheckBox chkTls = null!;
        private CheckBox chkAceptarCertDev = null!;
        private Button btnConectar = null!;
        private Button btnHealth = null!;
        private Button btnLogout = null!;
        private Label lblEstado = null!;

        private Panel pnlAuth = null!;
        private TextBox txtAuthUsuario = null!;
        private TextBox txtAuthPassword = null!;
        private TextBox txtNombreInvitado = null!;
        private Label lblAuthEstado = null!;

        private TabControl tabs = null!;
        private TabPage tabJuego = null!;
        private TabPage tabPreguntas = null!;
        private TabPage tabReportes = null!;

        private Label lblModoActivo = null!;
        private Label lblFeedback = null!;
        private Label lblCategoria = null!;
        private Label lblPregunta = null!;
        private readonly Button[] btnOpciones = new Button[4];

        private TextBox txtIdPregunta = null!;
        private TextBox txtEnunciado = null!;
        private TextBox txtCorrecta = null!;
        private TextBox txtInc1 = null!;
        private TextBox txtInc2 = null!;
        private TextBox txtInc3 = null!;
        private ComboBox cmbCategoria = null!;
        private CheckBox chkDificil = null!;
        private TextBox txtListadoPreguntas = null!;

        private Button btnMejores = null!;
        private Button btnPeores = null!;
        private TextBox txtResultadoReporte = null!;

        private TextBox txtConsola = null!;
        private TextBox txtComandoManual = null!;

        public Form1()
        {
            InitializeComponent();
            ArmarInterfaz();
            this.FormClosing += (s, e) => CerrarConexion();
        }

        private void ArmarInterfaz()
        {
            this.Text = "Preguntalos · Cliente Desktop (Sockets TCP / NDJSON)";
            this.Size = new Size(1020, 780);
            this.MinimumSize = new Size(900, 700);
            this.StartPosition = FormStartPosition.CenterScreen;
            this.BackColor = bgVentana;
            this.Font = new Font("Segoe UI", 9.5f);

            TableLayoutPanel root = new TableLayoutPanel
            {
                Dock = DockStyle.Fill,
                ColumnCount = 1,
                RowCount = 3,
                BackColor = bgVentana,
                Margin = new Padding(0),
                Padding = new Padding(0)
            };
            root.RowStyles.Add(new RowStyle(SizeType.AutoSize));
            root.RowStyles.Add(new RowStyle(SizeType.Percent, 100f));
            root.RowStyles.Add(new RowStyle(SizeType.Absolute, 180f));

            root.Controls.Add(CrearHeader(), 0, 0);
            root.Controls.Add(CrearCentro(), 0, 1);
            root.Controls.Add(CrearConsola(), 0, 2);

            this.Controls.Add(root);
        }

        private Control CrearHeader()
        {
            TableLayoutPanel header = new TableLayoutPanel
            {
                Dock = DockStyle.Top,
                AutoSize = true,
                ColumnCount = 1,
                RowCount = 2,
                BackColor = bgHeader,
                Padding = new Padding(16, 12, 16, 12),
                Margin = new Padding(0)
            };

            FlowLayoutPanel filaTitulo = new FlowLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                WrapContents = false,
                Margin = new Padding(0, 0, 0, 8)
            };

            Label lblTitulo = new Label
            {
                Text = "PREGUNTALOS",
                ForeColor = Color.White,
                Font = new Font("Segoe UI", 13.5f, FontStyle.Bold),
                AutoSize = true,
                Margin = new Padding(0, 0, 14, 0)
            };

            lblEstado = new Label
            {
                Text = "● Desconectado",
                ForeColor = Color.FromArgb(248, 113, 113),
                Font = new Font("Segoe UI", 9.5f, FontStyle.Bold),
                AutoSize = true,
                Margin = new Padding(0, 5, 0, 0)
            };

            filaTitulo.Controls.Add(lblTitulo);
            filaTitulo.Controls.Add(lblEstado);

            FlowLayoutPanel filaConexion = new FlowLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                WrapContents = true,
                Margin = new Padding(0)
            };

            txtHost = new TextBox { Text = "127.0.0.1", Width = 120, BorderStyle = BorderStyle.FixedSingle, Margin = new Padding(4, 3, 12, 3) };
            txtPuerto = new TextBox { Text = "8080", Width = 62, BorderStyle = BorderStyle.FixedSingle, Margin = new Padding(4, 3, 12, 3) };

            chkTls = new CheckBox
            {
                Text = "Usar TLS",
                ForeColor = Color.FromArgb(203, 213, 225),
                AutoSize = true,
                Margin = new Padding(0, 5, 8, 0)
            };
            chkAceptarCertDev = new CheckBox
            {
                Text = "Cert. dev",
                ForeColor = Color.FromArgb(148, 163, 184),
                AutoSize = true,
                Checked = true,
                Enabled = false,
                Margin = new Padding(0, 5, 12, 0)
            };
            chkTls.CheckedChanged += (s, e) => chkAceptarCertDev.Enabled = chkTls.Checked && !conectado;

            btnConectar = CrearBoton("Conectar", colorPrimario, Color.White);
            btnConectar.Margin = new Padding(0, 0, 8, 0);
            btnConectar.Click += BtnConectar_Click;

            btnHealth = CrearBoton("Health", colorCian, Color.White);
            btnHealth.Margin = new Padding(0, 0, 8, 0);
            btnHealth.Click += async (s, e) =>
            {
                if (await AsegurarConexionAsync())
                {
                    await EnviarComandoAsync("sistema", "health");
                }
            };

            btnLogout = CrearBoton("Cerrar sesión", colorAmbar, Color.White);
            btnLogout.Margin = new Padding(0, 0, 0, 0);
            btnLogout.Visible = false;
            btnLogout.Click += async (s, e) => await EnviarComandoAsync("auth", "logout");

            filaConexion.Controls.Add(CrearLabelHeader("Host:"));
            filaConexion.Controls.Add(txtHost);
            filaConexion.Controls.Add(CrearLabelHeader("Puerto:"));
            filaConexion.Controls.Add(txtPuerto);
            filaConexion.Controls.Add(chkTls);
            filaConexion.Controls.Add(chkAceptarCertDev);
            filaConexion.Controls.Add(btnConectar);
            filaConexion.Controls.Add(btnHealth);
            filaConexion.Controls.Add(btnLogout);

            header.Controls.Add(filaTitulo, 0, 0);
            header.Controls.Add(filaConexion, 0, 1);
            return header;
        }

        private Label CrearLabelHeader(string texto)
        {
            return new Label
            {
                Text = texto,
                ForeColor = Color.FromArgb(203, 213, 225),
                AutoSize = true,
                Margin = new Padding(0, 6, 4, 0)
            };
        }

        private Control CrearCentro()
        {
            Panel pnlCentro = new Panel
            {
                Dock = DockStyle.Fill,
                Padding = new Padding(14, 12, 14, 6),
                BackColor = bgVentana
            };

            pnlAuth = CrearPanelAcceso();

            tabs = new TabControl
            {
                Dock = DockStyle.Fill,
                Padding = new Point(16, 6),
                Font = new Font("Segoe UI", 9.5f),
                Visible = false
            };

            tabJuego = CrearTabJuego();
            tabPreguntas = CrearTabPreguntas();
            tabReportes = CrearTabReportes();
            tabs.TabPages.Add(tabJuego);

            pnlCentro.Controls.Add(tabs);
            pnlCentro.Controls.Add(pnlAuth);
            return pnlCentro;
        }

        private Panel CrearPanelAcceso()
        {
            Panel contenedor = new Panel
            {
                Dock = DockStyle.Fill,
                BackColor = bgVentana
            };

            TableLayoutPanel card = new TableLayoutPanel
            {
                AutoSize = true,
                ColumnCount = 2,
                RowCount = 9,
                BackColor = bgCard,
                Padding = new Padding(26, 22, 26, 22),
                MaximumSize = new Size(560, 0),
                MinimumSize = new Size(520, 0)
            };
            card.ColumnStyles.Add(new ColumnStyle(SizeType.AutoSize));
            card.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100f));

            Label lblTitulo = new Label
            {
                Text = "Ingresá a Preguntalos",
                Font = new Font("Segoe UI", 14f, FontStyle.Bold),
                ForeColor = colorTexto,
                AutoSize = true,
                Margin = new Padding(0, 0, 0, 4)
            };
            card.Controls.Add(lblTitulo, 0, 0);
            card.SetColumnSpan(lblTitulo, 2);

            Label lblSub = new Label
            {
                Text = "Iniciá sesión, creá una cuenta para guardar historial e insignias, o jugá como invitado.",
                ForeColor = colorSuave,
                AutoSize = true,
                MaximumSize = new Size(460, 0),
                Margin = new Padding(0, 0, 0, 14)
            };
            card.Controls.Add(lblSub, 0, 1);
            card.SetColumnSpan(lblSub, 2);

            txtAuthUsuario = CrearTextBoxTabla();
            txtAuthUsuario.Margin = new Padding(0, 4, 0, 4);

            txtAuthPassword = CrearTextBoxTabla();
            txtAuthPassword.UseSystemPasswordChar = true;
            txtAuthPassword.Margin = new Padding(0, 4, 0, 4);

            card.Controls.Add(CrearLabelForm("Usuario:"), 0, 2);
            card.Controls.Add(txtAuthUsuario, 1, 2);
            card.Controls.Add(CrearLabelForm("Contraseña:"), 0, 3);
            card.Controls.Add(txtAuthPassword, 1, 3);

            FlowLayoutPanel filaBotonesCuenta = new FlowLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                Margin = new Padding(0, 10, 0, 14)
            };

            Button btnLogin = CrearBoton("Iniciar sesión", colorPrimario, Color.White);
            btnLogin.Margin = new Padding(0, 0, 10, 0);
            btnLogin.Click += async (s, e) => await EjecutarAuthCuentaAsync("login");

            Button btnRegistro = CrearBoton("Registrarse", colorVerde, Color.White);
            btnRegistro.Margin = new Padding(0, 0, 0, 0);
            btnRegistro.Click += async (s, e) => await EjecutarAuthCuentaAsync("registro");

            filaBotonesCuenta.Controls.Add(btnLogin);
            filaBotonesCuenta.Controls.Add(btnRegistro);
            card.Controls.Add(filaBotonesCuenta, 1, 4);

            Panel separador = new Panel
            {
                Height = 1,
                Dock = DockStyle.Fill,
                BackColor = Color.FromArgb(226, 232, 240),
                Margin = new Padding(0, 6, 0, 14)
            };
            card.Controls.Add(separador, 0, 5);
            card.SetColumnSpan(separador, 2);

            txtNombreInvitado = CrearTextBoxTabla();
            txtNombreInvitado.PlaceholderText = "Opcional (ej. Visitante)";
            txtNombreInvitado.Margin = new Padding(0, 4, 0, 4);

            card.Controls.Add(CrearLabelForm("Invitado:"), 0, 6);
            card.Controls.Add(txtNombreInvitado, 1, 6);

            FlowLayoutPanel filaInvitado = new FlowLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                Margin = new Padding(0, 8, 0, 10)
            };

            Button btnInvitado = CrearBoton("Entrar como invitado", colorCian, Color.White);
            btnInvitado.Margin = new Padding(0, 0, 10, 0);
            btnInvitado.Click += async (s, e) => await EjecutarAuthInvitadoAsync();

            Label lblNotaInvitado = new Label
            {
                Text = "Sin cuenta · no guarda historial ni insignias",
                ForeColor = colorSuave,
                AutoSize = true,
                Margin = new Padding(0, 8, 0, 0)
            };
            filaInvitado.Controls.Add(btnInvitado);
            filaInvitado.Controls.Add(lblNotaInvitado);
            card.Controls.Add(filaInvitado, 1, 7);

            lblAuthEstado = new Label
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                MaximumSize = new Size(460, 0),
                ForeColor = colorSuave,
                Font = new Font("Segoe UI", 9f, FontStyle.Bold),
                Text = "Completá tus datos o entrá como invitado (se conectará automáticamente si aún no lo estás).",
                Margin = new Padding(0, 8, 0, 0)
            };
            card.Controls.Add(lblAuthEstado, 0, 8);
            card.SetColumnSpan(lblAuthEstado, 2);

            contenedor.Controls.Add(card);
            contenedor.Resize += (s, e) =>
            {
                card.Left = Math.Max(0, (contenedor.ClientSize.Width - card.Width) / 2);
                card.Top = Math.Max(12, (contenedor.ClientSize.Height - card.Height) / 2);
            };
            return contenedor;
        }

        private async Task<bool> AsegurarConexionAsync()
        {
            if (conectado)
            {
                return true;
            }
            return await ConectarInternoAsync();
        }

        private async Task EjecutarAuthCuentaAsync(string accion)
        {
            if (!await AsegurarConexionAsync())
            {
                return;
            }
            lblAuthEstado.ForeColor = colorPrimario;
            lblAuthEstado.Text = accion == "login" ? "Verificando credenciales..." : "Creando cuenta...";

            await EnviarComandoAsync("auth", accion, new Dictionary<string, string>
            {
                ["username"] = txtAuthUsuario.Text.Trim(),
                ["password"] = txtAuthPassword.Text
            });
        }

        private async Task EjecutarAuthInvitadoAsync()
        {
            if (!await AsegurarConexionAsync())
            {
                return;
            }
            lblAuthEstado.ForeColor = colorCian;
            lblAuthEstado.Text = "Ingresando en modo invitado...";

            Dictionary<string, string>? parametros = null;
            if (!string.IsNullOrWhiteSpace(txtNombreInvitado.Text))
            {
                parametros = new Dictionary<string, string>
                {
                    ["nombre"] = txtNombreInvitado.Text.Trim()
                };
            }
            await EnviarComandoAsync("auth", "invitado", parametros);
        }

        private TabPage CrearTabJuego()
        {
            TabPage tab = new TabPage("Jugar") { BackColor = bgVentana, Padding = new Padding(12) };

            TableLayoutPanel layout = new TableLayoutPanel
            {
                Dock = DockStyle.Fill,
                ColumnCount = 1,
                RowCount = 4,
                BackColor = bgVentana
            };
            layout.RowStyles.Add(new RowStyle(SizeType.AutoSize));
            layout.RowStyles.Add(new RowStyle(SizeType.AutoSize));
            layout.RowStyles.Add(new RowStyle(SizeType.Percent, 48f));
            layout.RowStyles.Add(new RowStyle(SizeType.Percent, 52f));

            FlowLayoutPanel pnlModos = new FlowLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                WrapContents = true,
                Margin = new Padding(0, 0, 0, 8)
            };

            Button btnClasico = CrearBoton("▶  Modo Clásico (por categorías)", colorPrimario, Color.White);
            btnClasico.Margin = new Padding(0, 0, 10, 4);
            btnClasico.Click += async (s, e) =>
            {
                lblModoActivo.Text = "MODO CLÁSICO · Juntá insignias por categoría";
                await EnviarComandoAsync("juego", "iniciar", new Dictionary<string, string> { ["modo"] = "clasico" });
            };

            Button btnExamen = CrearBoton("Modo Examen (5 al azar)", colorCian, Color.White);
            btnExamen.Margin = new Padding(0, 0, 10, 4);
            btnExamen.Click += async (s, e) =>
            {
                lblModoActivo.Text = "MODO EXAMEN · Aprobás con 60% o más";
                await EnviarComandoAsync("juego", "iniciar", new Dictionary<string, string> { ["modo"] = "examen" });
            };

            Button btnTerminar = CrearBoton("Terminar partida", Color.White, colorRojo);
            btnTerminar.FlatAppearance.BorderSize = 1;
            btnTerminar.FlatAppearance.BorderColor = Color.FromArgb(252, 165, 165);
            btnTerminar.Margin = new Padding(0, 0, 14, 4);
            btnTerminar.Click += async (s, e) => await EnviarComandoAsync("juego", "terminar");

            lblModoActivo = new Label
            {
                Text = "Elegí un modo para empezar",
                ForeColor = colorSuave,
                Font = new Font("Segoe UI", 9f, FontStyle.Bold),
                AutoSize = true,
                Margin = new Padding(0, 9, 0, 0)
            };

            pnlModos.Controls.AddRange(new Control[] { btnClasico, btnExamen, btnTerminar, lblModoActivo });

            lblFeedback = new Label
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                MinimumSize = new Size(0, 38),
                Text = "Elegí Modo Clásico o Modo Examen para jugar.",
                TextAlign = ContentAlignment.MiddleLeft,
                Padding = new Padding(12, 8, 12, 8),
                Margin = new Padding(0, 0, 0, 10),
                BackColor = Color.FromArgb(224, 231, 255),
                ForeColor = Color.FromArgb(55, 48, 163),
                Font = new Font("Segoe UI", 9.5f, FontStyle.Bold)
            };

            Panel pnlPregunta = new Panel
            {
                Dock = DockStyle.Fill,
                BackColor = bgCard,
                Padding = new Padding(16, 14, 16, 14),
                Margin = new Padding(0, 0, 0, 10)
            };

            lblCategoria = new Label
            {
                Text = "PREGUNTA",
                ForeColor = colorPrimario,
                Font = new Font("Segoe UI", 9f, FontStyle.Bold),
                Dock = DockStyle.Top,
                AutoSize = true,
                Padding = new Padding(0, 0, 0, 6)
            };

            lblPregunta = new Label
            {
                Text = "Todavía no hay una pregunta activa.",
                ForeColor = colorTexto,
                Font = new Font("Segoe UI", 12.5f, FontStyle.Bold),
                Dock = DockStyle.Fill,
                TextAlign = ContentAlignment.TopLeft
            };

            pnlPregunta.Controls.Add(lblPregunta);
            pnlPregunta.Controls.Add(lblCategoria);

            TableLayoutPanel gridOpciones = new TableLayoutPanel
            {
                Dock = DockStyle.Fill,
                ColumnCount = 2,
                RowCount = 2,
                BackColor = bgVentana,
                Margin = new Padding(0)
            };
            gridOpciones.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 50f));
            gridOpciones.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 50f));
            gridOpciones.RowStyles.Add(new RowStyle(SizeType.Percent, 50f));
            gridOpciones.RowStyles.Add(new RowStyle(SizeType.Percent, 50f));

            for (int i = 0; i < 4; i++)
            {
                int opcion = i + 1;
                btnOpciones[i] = new Button
                {
                    Text = "Opción " + opcion,
                    Dock = DockStyle.Fill,
                    FlatStyle = FlatStyle.Flat,
                    BackColor = Color.FromArgb(241, 245, 249),
                    ForeColor = colorTexto,
                    Font = new Font("Segoe UI", 10.5f, FontStyle.Bold),
                    TextAlign = ContentAlignment.MiddleLeft,
                    Padding = new Padding(14, 0, 14, 0),
                    Margin = new Padding(i % 2 == 0 ? 0 : 6, 4, i % 2 == 0 ? 6 : 0, 4),
                    Cursor = Cursors.Hand,
                    Enabled = false
                };
                btnOpciones[i].FlatAppearance.BorderColor = Color.FromArgb(203, 213, 225);
                btnOpciones[i].FlatAppearance.BorderSize = 1;
                btnOpciones[i].Click += async (s, e) =>
                    await EnviarComandoAsync("juego", "responder", new Dictionary<string, string>
                    {
                        ["respuesta"] = opcion.ToString()
                    });
                gridOpciones.Controls.Add(btnOpciones[i], i % 2, i / 2);
            }

            layout.Controls.Add(pnlModos, 0, 0);
            layout.Controls.Add(lblFeedback, 0, 1);
            layout.Controls.Add(pnlPregunta, 0, 2);
            layout.Controls.Add(gridOpciones, 0, 3);

            tab.Controls.Add(layout);
            return tab;
        }

        private TabPage CrearTabPreguntas()
        {
            TabPage tab = new TabPage("Admin Preguntas") { BackColor = bgVentana, Padding = new Padding(12) };

            TableLayoutPanel layout = new TableLayoutPanel
            {
                Dock = DockStyle.Fill,
                ColumnCount = 1,
                RowCount = 2,
                BackColor = bgVentana
            };
            layout.RowStyles.Add(new RowStyle(SizeType.AutoSize));
            layout.RowStyles.Add(new RowStyle(SizeType.Percent, 100f));

            TableLayoutPanel form = new TableLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                ColumnCount = 4,
                RowCount = 6,
                BackColor = bgCard,
                Padding = new Padding(14),
                Margin = new Padding(0, 0, 0, 10)
            };
            form.ColumnStyles.Add(new ColumnStyle(SizeType.AutoSize));
            form.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 50f));
            form.ColumnStyles.Add(new ColumnStyle(SizeType.AutoSize));
            form.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 50f));

            Label lblSec = new Label
            {
                Text = "Administración de preguntas (solo ADMIN)",
                ForeColor = colorTexto,
                Font = new Font("Segoe UI", 10.5f, FontStyle.Bold),
                AutoSize = true,
                Margin = new Padding(0, 0, 0, 10)
            };
            form.Controls.Add(lblSec, 0, 0);
            form.SetColumnSpan(lblSec, 4);

            txtIdPregunta = CrearTextBoxTabla();
            txtIdPregunta.PlaceholderText = "Solo para editar o borrar";
            txtEnunciado = CrearTextBoxTabla();
            txtCorrecta = CrearTextBoxTabla();
            txtInc1 = CrearTextBoxTabla();
            txtInc2 = CrearTextBoxTabla();
            txtInc3 = CrearTextBoxTabla();

            form.Controls.Add(CrearLabelForm("Enunciado:"), 0, 1);
            form.Controls.Add(txtEnunciado, 1, 1);
            form.SetColumnSpan(txtEnunciado, 3);

            form.Controls.Add(CrearLabelForm("Correcta:"), 0, 2);
            form.Controls.Add(txtCorrecta, 1, 2);
            form.Controls.Add(CrearLabelForm("Incorrecta 1:"), 2, 2);
            form.Controls.Add(txtInc1, 3, 2);

            form.Controls.Add(CrearLabelForm("Incorrecta 2:"), 0, 3);
            form.Controls.Add(txtInc2, 1, 3);
            form.Controls.Add(CrearLabelForm("Incorrecta 3:"), 2, 3);
            form.Controls.Add(txtInc3, 3, 3);

            form.Controls.Add(CrearLabelForm("ID (Edit/Del):"), 0, 4);
            form.Controls.Add(txtIdPregunta, 1, 4);
            form.Controls.Add(CrearLabelForm("Categoría:"), 2, 4);

            FlowLayoutPanel filaCatDif = new FlowLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                WrapContents = false,
                Margin = new Padding(0, 2, 0, 0)
            };

            cmbCategoria = new ComboBox
            {
                Width = 140,
                DropDownStyle = ComboBoxStyle.DropDownList,
                Margin = new Padding(0, 2, 12, 0)
            };
            cmbCategoria.Items.AddRange(new object[] { "historia", "ciencia", "deporte", "geografia", "arte" });
            cmbCategoria.SelectedIndex = 0;

            chkDificil = new CheckBox
            {
                Text = "Difícil",
                AutoSize = true,
                ForeColor = colorTexto,
                Margin = new Padding(0, 5, 0, 0)
            };
            filaCatDif.Controls.Add(cmbCategoria);
            filaCatDif.Controls.Add(chkDificil);
            form.Controls.Add(filaCatDif, 3, 4);

            FlowLayoutPanel filaAcciones = new FlowLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                WrapContents = true,
                Margin = new Padding(0, 8, 0, 0)
            };

            Button btnAlta = CrearBoton("+ Alta", colorVerde, Color.White);
            btnAlta.Margin = new Padding(0, 0, 8, 0);
            btnAlta.Click += async (s, e) => await EnviarComandoAsync("pregunta", "alta", ConstruirParametrosPregunta(incluirId: false));

            Button btnEditar = CrearBoton("Editar #ID", colorAmbar, Color.White);
            btnEditar.Margin = new Padding(0, 0, 8, 0);
            btnEditar.Click += async (s, e) => await EnviarComandoAsync("pregunta", "editar", ConstruirParametrosPregunta(incluirId: true));

            Button btnBorrar = CrearBoton("Borrar #ID", colorRojo, Color.White);
            btnBorrar.Margin = new Padding(0, 0, 8, 0);
            btnBorrar.Click += async (s, e) => await EnviarComandoAsync("pregunta", "borrar", new Dictionary<string, string>
            {
                ["id"] = txtIdPregunta.Text.Trim()
            });

            Button btnListar = CrearBoton("Actualizar lista", colorPrimario, Color.White);
            btnListar.Click += async (s, e) => await EnviarComandoAsync("pregunta", "listar");

            filaAcciones.Controls.AddRange(new Control[] { btnAlta, btnEditar, btnBorrar, btnListar });
            form.Controls.Add(filaAcciones, 1, 5);
            form.SetColumnSpan(filaAcciones, 3);

            txtListadoPreguntas = new TextBox
            {
                Dock = DockStyle.Fill,
                Multiline = true,
                ReadOnly = true,
                ScrollBars = ScrollBars.Vertical,
                BackColor = Color.White,
                ForeColor = colorTexto,
                Font = new Font("Segoe UI", 9.5f),
                Text = "Tocá 'Actualizar lista' para ver las preguntas cargadas."
            };

            layout.Controls.Add(form, 0, 0);
            layout.Controls.Add(txtListadoPreguntas, 0, 1);

            tab.Controls.Add(layout);
            return tab;
        }

        private Dictionary<string, string> ConstruirParametrosPregunta(bool incluirId)
        {
            string categoria = cmbCategoria.SelectedItem?.ToString() ?? "historia";
            Dictionary<string, string> dict = new()
            {
                ["enunciado"] = txtEnunciado.Text.Trim(),
                ["correcta"] = txtCorrecta.Text.Trim(),
                ["inc1"] = txtInc1.Text.Trim(),
                ["inc2"] = txtInc2.Text.Trim(),
                ["inc3"] = txtInc3.Text.Trim(),
                ["categoria"] = categoria,
                ["dificultad"] = chkDificil.Checked ? "true" : "false"
            };
            if (incluirId)
            {
                dict["id"] = txtIdPregunta.Text.Trim();
            }
            return dict;
        }

        private TabPage CrearTabReportes()
        {
            TabPage tab = new TabPage("Reportes") { BackColor = bgVentana, Padding = new Padding(12) };

            TableLayoutPanel layout = new TableLayoutPanel
            {
                Dock = DockStyle.Fill,
                ColumnCount = 1,
                RowCount = 2,
                BackColor = bgVentana
            };
            layout.RowStyles.Add(new RowStyle(SizeType.AutoSize));
            layout.RowStyles.Add(new RowStyle(SizeType.Percent, 100f));

            FlowLayoutPanel pnlBotones = new FlowLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                WrapContents = true,
                Margin = new Padding(0, 0, 0, 10)
            };

            Button btnInsignias = CrearBoton("Mis Insignias", colorPrimario, Color.White);
            btnInsignias.Click += async (s, e) => await EnviarComandoAsync("reporte", "insignias");

            Button btnPartidas = CrearBoton("Mis Partidas", colorPrimario, Color.White);
            btnPartidas.Click += async (s, e) => await EnviarComandoAsync("reporte", "partidas");

            Button btnRanking = CrearBoton("Ranking Jugadores", colorVerde, Color.White);
            btnRanking.Click += async (s, e) => await EnviarComandoAsync("reporte", "ranking");

            btnMejores = CrearBoton("Top 5 Mejores (Admin)", colorCian, Color.White);
            btnMejores.Click += async (s, e) => await EnviarComandoAsync("reporte", "preguntas");

            btnPeores = CrearBoton("Top 5 Peores (Admin)", colorAmbar, Color.White);
            btnPeores.Click += async (s, e) => await EnviarComandoAsync("reporte", "peores");

            foreach (Button b in new[] { btnInsignias, btnPartidas, btnRanking, btnMejores, btnPeores })
            {
                b.Margin = new Padding(0, 0, 8, 6);
                pnlBotones.Controls.Add(b);
            }

            txtResultadoReporte = new TextBox
            {
                Dock = DockStyle.Fill,
                Multiline = true,
                ReadOnly = true,
                ScrollBars = ScrollBars.Vertical,
                BackColor = bgCard,
                ForeColor = colorTexto,
                Font = new Font("Consolas", 10.5f),
                Text = "Hacé clic en cualquiera de los reportes de arriba para verlo acá."
            };

            layout.Controls.Add(pnlBotones, 0, 0);
            layout.Controls.Add(txtResultadoReporte, 0, 1);

            tab.Controls.Add(layout);
            return tab;
        }

        private Control CrearConsola()
        {
            TableLayoutPanel consolaPanel = new TableLayoutPanel
            {
                Dock = DockStyle.Fill,
                ColumnCount = 1,
                RowCount = 3,
                Padding = new Padding(14, 0, 14, 12),
                BackColor = bgVentana,
                Margin = new Padding(0)
            };
            consolaPanel.RowStyles.Add(new RowStyle(SizeType.AutoSize));
            consolaPanel.RowStyles.Add(new RowStyle(SizeType.Percent, 100f));
            consolaPanel.RowStyles.Add(new RowStyle(SizeType.AutoSize));

            TableLayoutPanel barra = new TableLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                ColumnCount = 2,
                RowCount = 1,
                Margin = new Padding(0, 0, 0, 4)
            };
            barra.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100f));
            barra.ColumnStyles.Add(new ColumnStyle(SizeType.AutoSize));

            Label lblLog = new Label
            {
                Text = "Consola de protocolo (Socket TCP · NDJSON / Texto · contraseñas enmascaradas)",
                ForeColor = colorSuave,
                Font = new Font("Segoe UI", 8.5f, FontStyle.Bold),
                AutoSize = true,
                Anchor = AnchorStyles.Left
            };

            Button btnLimpiarLog = new Button
            {
                Text = "Limpiar",
                AutoSize = true,
                AutoSizeMode = AutoSizeMode.GrowAndShrink,
                FlatStyle = FlatStyle.Flat,
                BackColor = Color.White,
                ForeColor = colorSuave,
                Font = new Font("Segoe UI", 8f),
                Padding = new Padding(8, 2, 8, 2),
                Margin = new Padding(0)
            };
            btnLimpiarLog.FlatAppearance.BorderColor = Color.LightGray;
            btnLimpiarLog.Click += (s, e) => txtConsola.Clear();

            barra.Controls.Add(lblLog, 0, 0);
            barra.Controls.Add(btnLimpiarLog, 1, 0);

            txtConsola = new TextBox
            {
                Dock = DockStyle.Fill,
                Multiline = true,
                ReadOnly = true,
                ScrollBars = ScrollBars.Vertical,
                BackColor = Color.FromArgb(17, 24, 39),
                ForeColor = Color.FromArgb(203, 213, 225),
                BorderStyle = BorderStyle.None,
                Font = new Font("Consolas", 9f),
                Margin = new Padding(0, 0, 0, 6)
            };

            TableLayoutPanel manual = new TableLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                ColumnCount = 2,
                RowCount = 1,
                Margin = new Padding(0)
            };
            manual.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100f));
            manual.ColumnStyles.Add(new ColumnStyle(SizeType.AutoSize));

            txtComandoManual = new TextBox
            {
                Dock = DockStyle.Fill,
                Font = new Font("Consolas", 9.5f),
                Margin = new Padding(0, 2, 8, 0)
            };
            txtComandoManual.KeyDown += async (s, e) =>
            {
                if (e.KeyCode == Keys.Enter && !string.IsNullOrWhiteSpace(txtComandoManual.Text))
                {
                    e.SuppressKeyPress = true;
                    await EnviarLineaAsync(txtComandoManual.Text.Trim());
                    txtComandoManual.Clear();
                }
            };

            Button btnEnviarManual = CrearBoton("Enviar comando", colorTexto, Color.White);
            btnEnviarManual.Padding = new Padding(12, 4, 12, 4);
            btnEnviarManual.Margin = new Padding(0);
            btnEnviarManual.Click += async (s, e) =>
            {
                if (!string.IsNullOrWhiteSpace(txtComandoManual.Text))
                {
                    await EnviarLineaAsync(txtComandoManual.Text.Trim());
                    txtComandoManual.Clear();
                }
            };

            manual.Controls.Add(txtComandoManual, 0, 0);
            manual.Controls.Add(btnEnviarManual, 1, 0);

            consolaPanel.Controls.Add(barra, 0, 0);
            consolaPanel.Controls.Add(txtConsola, 0, 1);
            consolaPanel.Controls.Add(manual, 0, 2);
            return consolaPanel;
        }

        private Button CrearBoton(string texto, Color fondo, Color letra)
        {
            Button btn = new Button
            {
                Text = texto,
                AutoSize = true,
                AutoSizeMode = AutoSizeMode.GrowAndShrink,
                FlatStyle = FlatStyle.Flat,
                BackColor = fondo,
                ForeColor = letra,
                Font = new Font("Segoe UI", 9.5f, FontStyle.Bold),
                Padding = new Padding(14, 6, 14, 6),
                Cursor = Cursors.Hand
            };
            btn.FlatAppearance.BorderSize = 0;
            return btn;
        }

        private Label CrearLabelForm(string texto)
        {
            return new Label
            {
                Text = texto,
                ForeColor = colorTexto,
                AutoSize = true,
                Anchor = AnchorStyles.Left,
                Margin = new Padding(0, 6, 8, 6)
            };
        }

        private TextBox CrearTextBoxTabla()
        {
            return new TextBox
            {
                Dock = DockStyle.Fill,
                BorderStyle = BorderStyle.FixedSingle,
                Margin = new Padding(0, 4, 14, 4)
            };
        }

        private async void BtnConectar_Click(object? sender, EventArgs e)
        {
            if (conectado)
            {
                string salirJson = JsonSerializer.Serialize(new RequestDesconexion(), JsonOpciones);
                await EnviarLineaAsync(salirJson);
                CerrarConexion();
                return;
            }
            await ConectarInternoAsync();
        }

        private async Task<bool> ConectarInternoAsync()
        {
            try
            {
                if (!int.TryParse(txtPuerto.Text.Trim(), out int puerto) || puerto < 1 || puerto > 65535)
                {
                    lblAuthEstado.ForeColor = colorRojo;
                    lblAuthEstado.Text = "Puerto inválido.";
                    Log("[ERROR] Puerto inválido.");
                    return false;
                }

                string host = txtHost.Text.Trim();
                cliente = new TcpClient();
                await cliente.ConnectAsync(host, puerto);
                NetworkStream netStream = cliente.GetStream();

                if (chkTls.Checked)
                {
                    bool aceptarDev = chkAceptarCertDev.Checked;
                    SslStream sslStream = new SslStream(
                        netStream,
                        leaveInnerStreamOpen: false,
                        (sender, cert, chain, errors) =>
                        {
                            if (errors == SslPolicyErrors.None)
                            {
                                return true;
                            }
                            return aceptarDev && cert != null;
                        });

                    await sslStream.AuthenticateAsClientAsync(new SslClientAuthenticationOptions
                    {
                        TargetHost = host,
                        EnabledSslProtocols = SslProtocols.Tls12 | SslProtocols.Tls13
                    });
                    stream = sslStream;
                    usandoTlsActivo = true;
                    Log("[CLIENTE] Conectado a " + host + ":" + puerto + " [TLS · " + sslStream.SslProtocol + "]");
                }
                else
                {
                    stream = netStream;
                    usandoTlsActivo = false;
                    Log("[CLIENTE] Conectado a " + host + ":" + puerto + " [TCP plano]");
                }

                reader = new StreamReader(stream, new UTF8Encoding(false), detectEncodingFromByteOrderMarks: false, bufferSize: 4096, leaveOpen: true);
                conectado = true;
                chkTls.Enabled = false;
                chkAceptarCertDev.Enabled = false;

                string sufijoTls = usandoTlsActivo ? " [TLS]" : "";
                btnConectar.Text = "Desconectar";
                btnConectar.BackColor = colorRojo;
                lblEstado.Text = "● Conectado (sin sesión)" + sufijoTls;
                lblEstado.ForeColor = Color.FromArgb(250, 204, 21);

                _ = Task.Run(() => EscucharServidorAsync());
                return true;
            }
            catch (Exception ex)
            {
                lblAuthEstado.ForeColor = colorRojo;
                lblAuthEstado.Text = "No se pudo conectar: " + ex.Message;
                Log("[ERROR] No se pudo conectar: " + ex.Message);
                CerrarConexion();
                return false;
            }
        }

        private async Task EscucharServidorAsync()
        {
            try
            {
                while (conectado && reader != null)
                {
                    string? linea = await reader.ReadLineAsync();
                    if (linea == null)
                    {
                        break;
                    }
                    if (string.IsNullOrWhiteSpace(linea))
                    {
                        continue;
                    }

                    string lineaCapturada = linea;
                    if (!IsDisposed)
                    {
                        BeginInvoke(new Action(() => ProcesarLineaServidor(lineaCapturada)));
                    }
                }
            }
            catch
            {
            }
            finally
            {
                if (!IsDisposed)
                {
                    BeginInvoke(new Action(CerrarConexion));
                }
            }
        }

        private void ProcesarLineaServidor(string lineaBruta)
        {
            RespuestaServidor? respuesta = null;
            try
            {
                if (lineaBruta.TrimStart().StartsWith("{"))
                {
                    respuesta = JsonSerializer.Deserialize<RespuestaServidor>(lineaBruta, JsonOpciones);
                }
            }
            catch (JsonException)
            {
                respuesta = null;
            }

            if (respuesta == null)
            {
                Log("[SERVIDOR] " + lineaBruta);
                return;
            }

            string codigo = respuesta.Codigo ?? "";
            string tipo = respuesta.Tipo ?? "";
            string mensaje = respuesta.Mensaje ?? "";
            string recurso = (respuesta.Recurso ?? "").ToLowerInvariant();
            string accion = (respuesta.Accion ?? "").ToLowerInvariant();

            if (string.Equals(tipo, "prompt", StringComparison.OrdinalIgnoreCase))
            {
                if (!string.Equals(codigo, "INGRESE_MENSAJE", StringComparison.OrdinalIgnoreCase))
                {
                    Log("[SERVIDOR] " + mensaje);
                }
                return;
            }

            Log("[SERVIDOR · " + codigo + "]\r\n" + mensaje.TrimEnd());

            if (!respuesta.Ok)
            {
                if (recurso == "auth" || !tabs.Visible)
                {
                    lblAuthEstado.ForeColor = colorRojo;
                    lblAuthEstado.Text = mensaje;
                }
                ActualizarFeedback("Error: " + mensaje, esError: true);

                if (string.Equals(codigo, "SERVIDOR_LLENO", StringComparison.OrdinalIgnoreCase)
                    || string.Equals(codigo, "TIMEOUT_INACTIVIDAD", StringComparison.OrdinalIgnoreCase))
                {
                    lblCategoria.Text = string.Equals(codigo, "SERVIDOR_LLENO", StringComparison.OrdinalIgnoreCase)
                        ? "SERVIDOR LLENO"
                        : "SESIÓN EXPIRADA";
                    lblPregunta.Text = mensaje;
                    HabilitarOpciones(false);
                }
                return;
            }

            if (string.Equals(tipo, "sistema", StringComparison.OrdinalIgnoreCase))
            {
                if (string.Equals(codigo, "CONECTADO", StringComparison.OrdinalIgnoreCase))
                {
                    lblAuthEstado.ForeColor = colorVerde;
                    lblAuthEstado.Text = "Conectado. Iniciá sesión, registrate o entrá como invitado.";
                }
                return;
            }

            if (recurso == "auth")
            {
                ProcesarRespuestaAuth(mensaje);
                return;
            }

            if (recurso == "sistema")
            {
                if (!tabs.Visible)
                {
                    lblAuthEstado.ForeColor = colorCian;
                    lblAuthEstado.Text = mensaje;
                }
                ActualizarFeedback(mensaje);
                return;
            }

            if (recurso == "reporte")
            {
                txtResultadoReporte.Text = NormalizarSaltos(mensaje);
                return;
            }

            if (recurso == "pregunta")
            {
                if (accion == "alta" || accion == "editar" || accion == "borrar" || accion == "eliminar")
                {
                    txtListadoPreguntas.Text = NormalizarSaltos(mensaje) + Environment.NewLine
                        + Environment.NewLine + txtListadoPreguntas.Text;
                    txtIdPregunta.Clear();
                    txtEnunciado.Clear();
                    txtCorrecta.Clear();
                    txtInc1.Clear();
                    txtInc2.Clear();
                    txtInc3.Clear();
                    ActualizarFeedback(mensaje);
                }
                else if (accion == "listar")
                {
                    txtListadoPreguntas.Text = NormalizarSaltos(mensaje);
                }
                return;
            }

            if (recurso == "juego")
            {
                if (mensaje.IndexOf("Pregunta:", StringComparison.OrdinalIgnoreCase) >= 0)
                {
                    MostrarPreguntaEnUI(mensaje);
                    return;
                }

                int idxFin = mensaje.IndexOf("Juego terminado", StringComparison.OrdinalIgnoreCase);
                if (idxFin >= 0)
                {
                    string antes = mensaje.Substring(0, idxFin).Trim();
                    string resumen = mensaje.Substring(idxFin).Trim();
                    ActualizarFeedback(string.IsNullOrEmpty(antes) ? resumen : antes);
                    lblCategoria.Text = "PARTIDA FINALIZADA";
                    lblPregunta.Text = resumen;
                    HabilitarOpciones(false);
                    return;
                }

                ActualizarFeedback(mensaje);
                lblCategoria.Text = "SIN PARTIDA ACTIVA";
                lblPregunta.Text = mensaje;
                HabilitarOpciones(false);
            }
        }

        private void ProcesarRespuestaAuth(string mensaje)
        {
            if (mensaje.StartsWith("AUTH_OK", StringComparison.OrdinalIgnoreCase))
            {
                Dictionary<string, string> campos = ParsearCamposPipe(mensaje);
                usuarioActual = campos.GetValueOrDefault("usuario", "Usuario");
                rolActual = campos.GetValueOrDefault("rol", "INVITADO").ToUpperInvariant();
                tokenActual = campos.GetValueOrDefault("token", "");

                txtAuthPassword.Clear();
                AplicarPermisosUI(rolActual);

                pnlAuth.Visible = false;
                tabs.Visible = true;
                btnLogout.Visible = true;

                string sufijoTls = usandoTlsActivo ? " [TLS]" : "";
                lblEstado.Text = "● " + usuarioActual + " (" + rolActual + ")" + sufijoTls;
                lblEstado.ForeColor = Color.FromArgb(52, 211, 153);

                string bienvenida = rolActual == "INVITADO"
                    ? "Ingresaste como invitado (" + usuarioActual + "). Tus partidas no guardarán historial."
                    : "Sesión iniciada como " + usuarioActual + " (" + rolActual + ").";
                ActualizarFeedback(bienvenida);
                return;
            }

            if (mensaje.StartsWith("LOGOUT_OK", StringComparison.OrdinalIgnoreCase))
            {
                LimpiarSesionUI();
                lblAuthEstado.ForeColor = colorSuave;
                lblAuthEstado.Text = "Sesión cerrada. Podés iniciar sesión con otra cuenta o entrar como invitado.";
            }
        }

        private void AplicarPermisosUI(string rol)
        {
            tabs.TabPages.Clear();
            tabs.TabPages.Add(tabJuego);

            bool esAdmin = string.Equals(rol, "ADMIN", StringComparison.OrdinalIgnoreCase);
            bool esInvitado = string.Equals(rol, "INVITADO", StringComparison.OrdinalIgnoreCase);

            if (esAdmin)
            {
                tabs.TabPages.Add(tabPreguntas);
            }

            if (!esInvitado)
            {
                btnMejores.Visible = esAdmin;
                btnPeores.Visible = esAdmin;
                tabs.TabPages.Add(tabReportes);
            }

            tabs.SelectedTab = tabJuego;
        }

        private void LimpiarSesionUI()
        {
            usuarioActual = null;
            rolActual = null;
            tokenActual = null;

            tabs.Visible = false;
            pnlAuth.Visible = true;
            btnLogout.Visible = false;
            HabilitarOpciones(false);
            lblPregunta.Text = "Todavía no hay una pregunta activa.";
            lblCategoria.Text = "PREGUNTA";

            if (conectado)
            {
                string sufijoTls = usandoTlsActivo ? " [TLS]" : "";
                lblEstado.Text = "● Conectado (sin sesión)" + sufijoTls;
                lblEstado.ForeColor = Color.FromArgb(250, 204, 21);
            }
        }

        private static Dictionary<string, string> ParsearCamposPipe(string texto)
        {
            Dictionary<string, string> mapa = new(StringComparer.OrdinalIgnoreCase);
            string[] partes = texto.Split('|');
            foreach (string p in partes)
            {
                int eq = p.IndexOf('=');
                if (eq > 0)
                {
                    string k = p.Substring(0, eq).Trim();
                    string v = p.Substring(eq + 1).Trim();
                    mapa[k] = v;
                }
            }
            return mapa;
        }

        private void MostrarPreguntaEnUI(string bloque)
        {
            string[] lineas = bloque.Replace("\r", "").Split('\n');
            StringBuilder prefijo = new StringBuilder();
            bool vioPregunta = false;

            for (int i = 0; i < 4; i++)
            {
                btnOpciones[i].Text = "Opción " + (i + 1);
            }

            foreach (string raw in lineas)
            {
                string linea = raw.Trim();
                if (string.IsNullOrEmpty(linea)) continue;

                int idxPreg = linea.IndexOf("Pregunta:", StringComparison.OrdinalIgnoreCase);
                if (idxPreg >= 0)
                {
                    vioPregunta = true;
                    string cat = idxPreg > 0 ? linea.Substring(0, idxPreg).Trim().Trim('[', ']').ToUpper() : "PREGUNTA";
                    lblCategoria.Text = string.IsNullOrEmpty(cat) ? "PREGUNTA" : cat;
                    lblPregunta.Text = linea.Substring(idxPreg + "Pregunta:".Length).Trim();
                }
                else if (vioPregunta && linea.Length >= 3 && char.IsDigit(linea[0]) && linea[1] == ')')
                {
                    int num = linea[0] - '1';
                    if (num >= 0 && num < 4)
                    {
                        btnOpciones[num].Text = linea;
                    }
                }
                else if (!vioPregunta)
                {
                    if (prefijo.Length > 0) prefijo.Append(" · ");
                    prefijo.Append(linea);
                }
            }

            if (prefijo.Length > 0)
            {
                ActualizarFeedback(prefijo.ToString());
            }
            HabilitarOpciones(true);
        }

        private void ActualizarFeedback(string mensaje, bool esError = false)
        {
            lblFeedback.Text = mensaje.Replace("\r\n", " ").Replace("\n", " ");
            if (esError || mensaje.Contains("Incorrecto") || mensaje.Contains("DESAPROBADO") || mensaje.Contains("Error"))
            {
                lblFeedback.BackColor = Color.FromArgb(254, 226, 226);
                lblFeedback.ForeColor = Color.FromArgb(153, 27, 27);
            }
            else if (mensaje.Contains("¡Correcto!") || mensaje.Contains("APROBADO") || mensaje.StartsWith("Pregunta #"))
            {
                lblFeedback.BackColor = Color.FromArgb(209, 250, 229);
                lblFeedback.ForeColor = Color.FromArgb(6, 95, 70);
            }
            else
            {
                lblFeedback.BackColor = Color.FromArgb(224, 231, 255);
                lblFeedback.ForeColor = Color.FromArgb(55, 48, 163);
            }
        }

        private void HabilitarOpciones(bool habilitado)
        {
            for (int i = 0; i < 4; i++)
            {
                btnOpciones[i].Enabled = habilitado;
                btnOpciones[i].BackColor = habilitado ? Color.White : Color.FromArgb(241, 245, 249);
            }
        }

        private Task EnviarComandoAsync(string recurso, string accion, Dictionary<string, string>? parametros = null)
        {
            string json = JsonSerializer.Serialize(new RequestComando
            {
                Recurso = recurso,
                Accion = accion,
                Parametros = parametros
            }, JsonOpciones);
            return EnviarLineaAsync(json);
        }

        private async Task EnviarLineaAsync(string mensaje)
        {
            if (!conectado || stream == null)
            {
                Log("[AVISO] Primero hacé clic en Conectar.");
                return;
            }

            try
            {
                Log(">> " + EnmascararPasswordEnLog(mensaje));
                byte[] datos = Encoding.UTF8.GetBytes(mensaje + "\n");
                await stream.WriteAsync(datos, 0, datos.Length);
                await stream.FlushAsync();
            }
            catch (Exception ex)
            {
                Log("[ERROR] Falló el envío: " + ex.Message);
                CerrarConexion();
            }
        }

        private static string EnmascararPasswordEnLog(string texto)
        {
            string sanitizado = RegexPasswordJson.Replace(texto, "\"password\":\"***\"");
            return RegexPasswordTexto.Replace(sanitizado, "$1***");
        }

        private void CerrarConexion()
        {
            conectado = false;
            usandoTlsActivo = false;
            try { reader?.Dispose(); } catch { }
            try { stream?.Close(); } catch { }
            try { cliente?.Close(); } catch { }
            reader = null;
            stream = null;
            cliente = null;

            if (!IsDisposed && btnConectar != null)
            {
                LimpiarSesionUI();
                chkTls.Enabled = true;
                chkAceptarCertDev.Enabled = chkTls.Checked;
                btnConectar.Text = "Conectar";
                btnConectar.BackColor = colorPrimario;
                lblEstado.Text = "● Desconectado";
                lblEstado.ForeColor = Color.FromArgb(248, 113, 113);
            }
        }

        private static string NormalizarSaltos(string texto)
        {
            return texto.Replace("\r\n", "\n").Replace("\n", Environment.NewLine);
        }

        private void Log(string linea)
        {
            txtConsola.AppendText(NormalizarSaltos(linea) + Environment.NewLine);
        }
    }
}
