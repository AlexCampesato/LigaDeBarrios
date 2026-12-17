using System;
using System.Drawing;
using System.Net.Sockets;
using System.Text;
using System.Threading.Tasks;
using System.Windows.Forms;

namespace aplicacionSockets
{
    public partial class Form1 : Form
    {
        private TcpClient cliente;
        private NetworkStream stream;
        private bool conectado = false;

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

        private TextBox txtHost;
        private TextBox txtPuerto;
        private TextBox txtNombre;
        private Button btnConectar;
        private Label lblEstado;

        private Label lblModoActivo;
        private Label lblFeedback;
        private Label lblCategoria;
        private Label lblPregunta;
        private Button[] btnOpciones = new Button[4];

        private TextBox txtEnunciado;
        private TextBox txtCorrecta;
        private TextBox txtInc1;
        private TextBox txtInc2;
        private TextBox txtInc3;
        private ComboBox cmbCategoria;
        private CheckBox chkDificil;
        private TextBox txtListadoPreguntas;

        private TextBox txtResultadoReporte;

        private TextBox txtConsola;
        private TextBox txtComandoManual;

        public Form1()
        {
            InitializeComponent();
            ArmarInterfaz();
            this.FormClosing += (s, e) => CerrarConexion();
        }

        private void ArmarInterfaz()
        {
            this.Text = "Preguntalos · Cliente Desktop (Sockets TCP)";
            this.Size = new Size(1000, 760);
            this.MinimumSize = new Size(880, 680);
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
            root.RowStyles.Add(new RowStyle(SizeType.Absolute, 185f));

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

            txtHost = new TextBox { Text = "127.0.0.1", Width = 115, BorderStyle = BorderStyle.FixedSingle, Margin = new Padding(4, 3, 14, 3) };
            txtPuerto = new TextBox { Text = "8080", Width = 65, BorderStyle = BorderStyle.FixedSingle, Margin = new Padding(4, 3, 14, 3) };
            txtNombre = new TextBox { Text = "Alexis", Width = 170, BorderStyle = BorderStyle.FixedSingle, Margin = new Padding(4, 3, 16, 3) };

            btnConectar = CrearBoton("Conectar", colorPrimario, Color.White);
            btnConectar.Margin = new Padding(0, 0, 0, 0);
            btnConectar.Click += BtnConectar_Click;

            filaConexion.Controls.Add(CrearLabelHeader("Host:"));
            filaConexion.Controls.Add(txtHost);
            filaConexion.Controls.Add(CrearLabelHeader("Puerto:"));
            filaConexion.Controls.Add(txtPuerto);
            filaConexion.Controls.Add(CrearLabelHeader("Jugador:"));
            filaConexion.Controls.Add(txtNombre);
            filaConexion.Controls.Add(btnConectar);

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

            TabControl tabs = new TabControl
            {
                Dock = DockStyle.Fill,
                Padding = new Point(16, 6),
                Font = new Font("Segoe UI", 9.5f)
            };
            tabs.TabPages.Add(CrearTabJuego());
            tabs.TabPages.Add(CrearTabPreguntas());
            tabs.TabPages.Add(CrearTabReportes());

            pnlCentro.Controls.Add(tabs);
            return pnlCentro;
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

            // Fila 0: Modos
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
                await EnviarAsync("recurso=juego!accion=iniciar!modo=clasico");
            };

            Button btnExamen = CrearBoton("Modo Examen (5 al azar)", colorCian, Color.White);
            btnExamen.Margin = new Padding(0, 0, 10, 4);
            btnExamen.Click += async (s, e) =>
            {
                lblModoActivo.Text = "MODO EXAMEN · Aprobás con 60% o más";
                await EnviarAsync("recurso=juego!accion=iniciar!modo=examen");
            };

            Button btnTerminar = CrearBoton("Terminar partida", Color.White, colorRojo);
            btnTerminar.FlatAppearance.BorderSize = 1;
            btnTerminar.FlatAppearance.BorderColor = Color.FromArgb(252, 165, 165);
            btnTerminar.Margin = new Padding(0, 0, 14, 4);
            btnTerminar.Click += async (s, e) => await EnviarAsync("recurso=juego!accion=terminar");

            lblModoActivo = new Label
            {
                Text = "Elegí un modo para empezar",
                ForeColor = colorSuave,
                Font = new Font("Segoe UI", 9f, FontStyle.Bold),
                AutoSize = true,
                Margin = new Padding(0, 9, 0, 0)
            };

            pnlModos.Controls.AddRange(new Control[] { btnClasico, btnExamen, btnTerminar, lblModoActivo });

            // Fila 1: Banner feedback
            lblFeedback = new Label
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                MinimumSize = new Size(0, 38),
                Text = "Conectate arriba y elegí Modo Clásico o Modo Examen para jugar.",
                TextAlign = ContentAlignment.MiddleLeft,
                Padding = new Padding(12, 8, 12, 8),
                Margin = new Padding(0, 0, 0, 10),
                BackColor = Color.FromArgb(224, 231, 255),
                ForeColor = Color.FromArgb(55, 48, 163),
                Font = new Font("Segoe UI", 9.5f, FontStyle.Bold)
            };

            // Fila 2: Tarjeta pregunta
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

            // Fila 3: Grilla 2x2 de opciones responsiva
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
                btnOpciones[i].Click += async (s, e) => await EnviarAsync("recurso=juego!accion=responder!respuesta=" + opcion);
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
            TabPage tab = new TabPage("Preguntas") { BackColor = bgVentana, Padding = new Padding(12) };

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
                RowCount = 5,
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
                Text = "Cargar nueva pregunta",
                ForeColor = colorTexto,
                Font = new Font("Segoe UI", 10.5f, FontStyle.Bold),
                AutoSize = true,
                Margin = new Padding(0, 0, 0, 10)
            };
            form.Controls.Add(lblSec, 0, 0);
            form.SetColumnSpan(lblSec, 4);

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

            form.Controls.Add(CrearLabelForm("Categoría:"), 0, 4);

            FlowLayoutPanel filaAcciones = new FlowLayoutPanel
            {
                Dock = DockStyle.Fill,
                AutoSize = true,
                WrapContents = true,
                Margin = new Padding(0, 6, 0, 0)
            };

            cmbCategoria = new ComboBox
            {
                Width = 150,
                DropDownStyle = ComboBoxStyle.DropDownList,
                Margin = new Padding(0, 3, 14, 0)
            };
            cmbCategoria.Items.AddRange(new object[] { "historia", "ciencia", "deporte", "geografia", "arte" });
            cmbCategoria.SelectedIndex = 0;

            chkDificil = new CheckBox
            {
                Text = "Difícil",
                AutoSize = true,
                ForeColor = colorTexto,
                Margin = new Padding(0, 6, 18, 0)
            };

            Button btnAlta = CrearBoton("+ Guardar pregunta", colorVerde, Color.White);
            btnAlta.Margin = new Padding(0, 0, 10, 0);
            btnAlta.Click += async (s, e) =>
            {
                string cmd = string.Format(
                    "recurso=pregunta!accion=alta!enunciado={0}/correcta={1}/inc1={2}/inc2={3}/inc3={4}/categoria={5}/dificultad={6}",
                    txtEnunciado.Text.Trim(),
                    txtCorrecta.Text.Trim(),
                    txtInc1.Text.Trim(),
                    txtInc2.Text.Trim(),
                    txtInc3.Text.Trim(),
                    cmbCategoria.SelectedItem.ToString(),
                    chkDificil.Checked.ToString().ToLower()
                );
                await EnviarAsync(cmd);
            };

            Button btnListar = CrearBoton("Actualizar lista", colorPrimario, Color.White);
            btnListar.Click += async (s, e) => await EnviarAsync("recurso=pregunta!accion=listar");

            filaAcciones.Controls.AddRange(new Control[] { cmbCategoria, chkDificil, btnAlta, btnListar });
            form.Controls.Add(filaAcciones, 1, 4);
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
            btnInsignias.Click += async (s, e) => await EnviarAsync("recurso=reporte!accion=insignias");

            Button btnPartidas = CrearBoton("Mis Partidas", colorPrimario, Color.White);
            btnPartidas.Click += async (s, e) => await EnviarAsync("recurso=reporte!accion=partidas");

            Button btnMejores = CrearBoton("Top 5 Mejores", colorCian, Color.White);
            btnMejores.Click += async (s, e) => await EnviarAsync("recurso=reporte!accion=preguntas");

            Button btnPeores = CrearBoton("Top 5 Peores", colorAmbar, Color.White);
            btnPeores.Click += async (s, e) => await EnviarAsync("recurso=reporte!accion=peores");

            Button btnRanking = CrearBoton("Ranking Jugadores", colorVerde, Color.White);
            btnRanking.Click += async (s, e) => await EnviarAsync("recurso=reporte!accion=ranking");

            foreach (Button b in new[] { btnInsignias, btnPartidas, btnMejores, btnPeores, btnRanking })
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

            // Barra superior consola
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
                Text = "Consola de protocolo (Socket TCP)",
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

            // Fila manual abajo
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
                    await EnviarAsync(txtComandoManual.Text.Trim());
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
                    await EnviarAsync(txtComandoManual.Text.Trim());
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

        private async void BtnConectar_Click(object sender, EventArgs e)
        {
            if (conectado)
            {
                await EnviarAsync("desconectar");
                CerrarConexion();
                return;
            }

            try
            {
                int puerto = int.Parse(txtPuerto.Text.Trim());
                cliente = new TcpClient();
                await cliente.ConnectAsync(txtHost.Text.Trim(), puerto);
                stream = cliente.GetStream();
                conectado = true;
                btnConectar.Text = "Desconectar";
                btnConectar.BackColor = colorRojo;
                lblEstado.Text = "● Conectado (" + txtNombre.Text.Trim() + ")";
                lblEstado.ForeColor = Color.FromArgb(52, 211, 153);
                Log("[CLIENTE] Conectado a " + txtHost.Text + ":" + puerto);

                _ = Task.Run(() => EscucharServidorAsync());

                await Task.Delay(200);
                if (!string.IsNullOrWhiteSpace(txtNombre.Text))
                {
                    await EnviarAsync(txtNombre.Text.Trim());
                }
            }
            catch (Exception ex)
            {
                Log("[ERROR] No se pudo conectar: " + ex.Message);
                CerrarConexion();
            }
        }

        private async Task EscucharServidorAsync()
        {
            byte[] buffer = new byte[4096];
            try
            {
                int leidos;
                while (conectado && (leidos = await stream.ReadAsync(buffer, 0, buffer.Length)) > 0)
                {
                    string texto = Encoding.UTF8.GetString(buffer, 0, leidos);
                    BeginInvoke(new Action(() => ProcesarRespuestaServidor(texto)));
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

        private void ProcesarRespuestaServidor(string textoBruto)
        {
            Log("[SERVIDOR]\r\n" + textoBruto.TrimEnd());

            string limpio = LimpiarPromptMensaje(textoBruto);
            if (string.IsNullOrWhiteSpace(limpio))
            {
                return;
            }

            if (limpio.IndexOf("Pregunta:", StringComparison.OrdinalIgnoreCase) >= 0)
            {
                MostrarPreguntaEnUI(limpio);
                return;
            }

            int idxFin = limpio.IndexOf("Juego terminado", StringComparison.OrdinalIgnoreCase);
            if (idxFin >= 0)
            {
                string antes = limpio.Substring(0, idxFin).Trim();
                string resumen = limpio.Substring(idxFin).Trim();
                ActualizarFeedback(string.IsNullOrEmpty(antes) ? resumen : antes);
                lblCategoria.Text = "PARTIDA FINALIZADA";
                lblPregunta.Text = resumen;
                HabilitarOpciones(false);
                return;
            }

            if (limpio.Contains("No hay partida activa") || limpio.Contains("No hay juego activo"))
            {
                ActualizarFeedback(limpio);
                lblCategoria.Text = "SIN PARTIDA ACTIVA";
                lblPregunta.Text = limpio;
                HabilitarOpciones(false);
                return;
            }

            if (limpio.StartsWith("Pregunta #"))
            {
                txtListadoPreguntas.Text = limpio + Environment.NewLine + Environment.NewLine + txtListadoPreguntas.Text;
                txtEnunciado.Clear();
                txtCorrecta.Clear();
                txtInc1.Clear();
                txtInc2.Clear();
                txtInc3.Clear();
                return;
            }

            if (limpio.StartsWith("#") || limpio.Contains("No hay preguntas en la lista"))
            {
                txtListadoPreguntas.Text = limpio.Replace("\r\n", "\n").Replace("\n", Environment.NewLine);
                return;
            }

            if (limpio.StartsWith("Insignias de ") || limpio.Contains("jugaste ") ||
                limpio.StartsWith("===") || limpio.Contains("Todavía no hay"))
            {
                txtResultadoReporte.Text = limpio.Replace("\r\n", "\n").Replace("\n", Environment.NewLine);
            }
        }

        private string LimpiarPromptMensaje(string texto)
        {
            string[] lineas = texto.Replace("\r", "").Split('\n');
            StringBuilder sb = new StringBuilder();
            foreach (string linea in lineas)
            {
                if (linea.Trim().Equals("Ingrese mensaje", StringComparison.OrdinalIgnoreCase))
                {
                    continue;
                }
                sb.AppendLine(linea);
            }
            return sb.ToString().Trim();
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

        private void ActualizarFeedback(string mensaje)
        {
            lblFeedback.Text = mensaje.Replace("\r\n", " ").Replace("\n", " ");
            if (mensaje.Contains("¡Correcto!") || mensaje.Contains("APROBADO"))
            {
                lblFeedback.BackColor = Color.FromArgb(209, 250, 229);
                lblFeedback.ForeColor = Color.FromArgb(6, 95, 70);
            }
            else if (mensaje.Contains("Incorrecto") || mensaje.Contains("DESAPROBADO") || mensaje.Contains("Error"))
            {
                lblFeedback.BackColor = Color.FromArgb(254, 226, 226);
                lblFeedback.ForeColor = Color.FromArgb(153, 27, 27);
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

        private async Task EnviarAsync(string mensaje)
        {
            if (!conectado || stream == null)
            {
                Log("[AVISO] Primero hacé clic en Conectar.");
                return;
            }

            try
            {
                Log(">> " + mensaje);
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

        private void CerrarConexion()
        {
            conectado = false;
            try { stream?.Close(); } catch { }
            try { cliente?.Close(); } catch { }
            stream = null;
            cliente = null;
            if (!IsDisposed && btnConectar != null)
            {
                btnConectar.Text = "Conectar";
                btnConectar.BackColor = colorPrimario;
                lblEstado.Text = "● Desconectado";
                lblEstado.ForeColor = Color.FromArgb(248, 113, 113);
                HabilitarOpciones(false);
            }
        }

        private void Log(string linea)
        {
            string normalizado = linea.Replace("\r\n", "\n").Replace("\n", Environment.NewLine);
            txtConsola.AppendText(normalizado + Environment.NewLine);
        }
    }
}