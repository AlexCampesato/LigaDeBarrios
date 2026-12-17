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

        // Barra de conexión
        private TextBox txtHost;
        private TextBox txtPuerto;
        private TextBox txtNombre;
        private Button btnConectar;

        // Pestaña Juego
        private TextBox txtPreguntaActual;
        private Button btnIniciarClasico;
        private Button btnIniciarExamen;
        private Button btnTerminarJuego;
        private Button[] btnOpciones = new Button[4];

        // Pestaña Preguntas
        private TextBox txtEnunciado;
        private TextBox txtCorrecta;
        private TextBox txtInc1;
        private TextBox txtInc2;
        private TextBox txtInc3;
        private ComboBox cmbCategoria;
        private CheckBox chkDificil;

        // Consola / Log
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
            this.Text = "CuestionarioApp - Cliente Windows Forms (Sockets)";
            this.Size = new Size(820, 680);
            this.StartPosition = FormStartPosition.CenterScreen;
            this.Font = new Font("Segoe UI", 9.5f);

            // Panel superior de conexión
            Panel pnlTop = new Panel { Dock = DockStyle.Top, Height = 55, Padding = new Padding(10), BackColor = Color.WhiteSmoke };

            Label lblHost = new Label { Text = "Host:", Location = new Point(10, 17), AutoSize = true };
            txtHost = new TextBox { Text = "127.0.0.1", Location = new Point(52, 14), Width = 100 };

            Label lblPuerto = new Label { Text = "Puerto:", Location = new Point(165, 17), AutoSize = true };
            txtPuerto = new TextBox { Text = "8080", Location = new Point(218, 14), Width = 55 };

            Label lblNombre = new Label { Text = "Tu nombre:", Location = new Point(285, 17), AutoSize = true };
            txtNombre = new TextBox { Text = "Alexis", Location = new Point(365, 14), Width = 150 };

            btnConectar = new Button { Text = "Conectar", Location = new Point(530, 12), Width = 120, Height = 28 };
            btnConectar.Click += BtnConectar_Click;

            pnlTop.Controls.AddRange(new Control[] { lblHost, txtHost, lblPuerto, txtPuerto, lblNombre, txtNombre, btnConectar });

            // Tabs principales
            TabControl tabs = new TabControl { Dock = DockStyle.Top, Height = 360 };
            tabs.TabPages.Add(CrearTabJuego());
            tabs.TabPages.Add(CrearTabPreguntas());
            tabs.TabPages.Add(CrearTabreporte());

            // Panel inferior (consola de socket + comando manual)
            Panel pnlBottom = new Panel { Dock = DockStyle.Fill, Padding = new Padding(10) };

            Label lblLog = new Label { Text = "Respuesta del servidor (Socket TCP):", Dock = DockStyle.Top, Height = 22 };

            Panel pnlManual = new Panel { Dock = DockStyle.Bottom, Height = 34, Padding = new Padding(0, 5, 0, 0) };
            txtComandoManual = new TextBox { Dock = DockStyle.Fill };
            Button btnEnviarManual = new Button { Text = "Enviar comando", Dock = DockStyle.Right, Width = 130 };
            btnEnviarManual.Click += async (s, e) =>
            {
                if (!string.IsNullOrWhiteSpace(txtComandoManual.Text))
                {
                    await EnviarAsync(txtComandoManual.Text.Trim());
                    txtComandoManual.Clear();
                }
            };
            pnlManual.Controls.Add(txtComandoManual);
            pnlManual.Controls.Add(btnEnviarManual);

            txtConsola = new TextBox
            {
                Dock = DockStyle.Fill,
                Multiline = true,
                ReadOnly = true,
                ScrollBars = ScrollBars.Vertical,
                BackColor = Color.FromArgb(24, 24, 28),
                ForeColor = Color.Gainsboro,
                Font = new Font("Consolas", 9.5f)
            };

            pnlBottom.Controls.Add(txtConsola);
            pnlBottom.Controls.Add(lblLog);
            pnlBottom.Controls.Add(pnlManual);

            this.Controls.Add(pnlBottom);
            this.Controls.Add(tabs);
            this.Controls.Add(pnlTop);
        }

        private TabPage CrearTabJuego()
        {
            TabPage tab = new TabPage("Jugar");

            btnIniciarClasico = new Button { Text = "Iniciar Clásico", Location = new Point(15, 15), Width = 140, Height = 32 };
            btnIniciarClasico.Click += async (s, e) => await EnviarAsync("recurso=juego!accion=iniciar!modo=clasico");

            btnIniciarExamen = new Button { Text = "Iniciar Examen", Location = new Point(165, 15), Width = 140, Height = 32 };
            btnIniciarExamen.Click += async (s, e) => await EnviarAsync("recurso=juego!accion=iniciar!modo=examen");

            btnTerminarJuego = new Button { Text = "Terminar Partida", Location = new Point(315, 15), Width = 140, Height = 32 };
            btnTerminarJuego.Click += async (s, e) => await EnviarAsync("recurso=juego!accion=terminar");

            txtPreguntaActual = new TextBox
            {
                Location = new Point(15, 60),
                Size = new Size(760, 175),
                Multiline = true,
                ReadOnly = true,
                ScrollBars = ScrollBars.Vertical,
                Font = new Font("Segoe UI", 10.5f)
            };

            Label lblResp = new Label { Text = "Responder opción:", Location = new Point(15, 252), AutoSize = true };
            for (int i = 0; i < 4; i++)
            {
                int opcion = i + 1;
                btnOpciones[i] = new Button
                {
                    Text = "Opción " + opcion,
                    Location = new Point(145 + (i * 115), 245),
                    Width = 105,
                    Height = 36
                };
                btnOpciones[i].Click += async (s, e) => await EnviarAsync("recurso=juego!accion=responder!respuesta=" + opcion);
                tab.Controls.Add(btnOpciones[i]);
            }

            tab.Controls.AddRange(new Control[] { btnIniciarClasico, btnIniciarExamen, btnTerminarJuego, txtPreguntaActual, lblResp });
            return tab;
        }

        private TabPage CrearTabPreguntas()
        {
            TabPage tab = new TabPage("Preguntas");

            Button btnListar = new Button { Text = "Listar preguntas", Location = new Point(15, 15), Width = 150, Height = 30 };
            btnListar.Click += async (s, e) => await EnviarAsync("recurso=pregunta!accion=listar");

            int y = 60;
            txtEnunciado = AgregarCampo(tab, "Enunciado:", 15, y, 500); y += 35;
            txtCorrecta = AgregarCampo(tab, "Correcta:", 15, y, 240);
            txtInc1 = AgregarCampo(tab, "Incorrecta 1:", 380, y, 240); y += 35;
            txtInc2 = AgregarCampo(tab, "Incorrecta 2:", 15, y, 240);
            txtInc3 = AgregarCampo(tab, "Incorrecta 3:", 380, y, 240); y += 35;

            Label lblCat = new Label { Text = "Categoría:", Location = new Point(15, y + 4), AutoSize = true };
            cmbCategoria = new ComboBox
            {
                Location = new Point(110, y),
                Width = 160,
                DropDownStyle = ComboBoxStyle.DropDownList
            };
            cmbCategoria.Items.AddRange(new object[] { "historia", "ciencia", "deporte", "geografia", "arte" });
            cmbCategoria.SelectedIndex = 0;

            chkDificil = new CheckBox { Text = "Difícil", Location = new Point(295, y + 3), AutoSize = true };

            Button btnAlta = new Button { Text = "Guardar pregunta", Location = new Point(420, y - 2), Width = 160, Height = 30 };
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

            tab.Controls.AddRange(new Control[] { btnListar, lblCat, cmbCategoria, chkDificil, btnAlta });
            return tab;
        }

        private TabPage CrearTabreporte()
        {
            TabPage tab = new TabPage("reporte");

            Button btnInsignias = new Button { Text = "Mis Insignias", Location = new Point(20, 25), Width = 160, Height = 36 };
            btnInsignias.Click += async (s, e) => await EnviarAsync("recurso=reporte!accion=insignias");

            Button btnPartidas = new Button { Text = "Mis Partidas", Location = new Point(200, 25), Width = 160, Height = 36 };
            btnPartidas.Click += async (s, e) => await EnviarAsync("recurso=reporte!accion=partidas");

            Button btnMejores = new Button { Text = "Top Preguntas", Location = new Point(20, 80), Width = 160, Height = 36 };
            btnMejores.Click += async (s, e) => await EnviarAsync("recurso=reporte!accion=preguntas");

            Button btnRanking = new Button { Text = "Ranking Jugadores", Location = new Point(200, 80), Width = 160, Height = 36 };
            btnRanking.Click += async (s, e) => await EnviarAsync("recurso=reporte!accion=ranking");

            tab.Controls.AddRange(new Control[] { btnInsignias, btnPartidas, btnMejores, btnRanking });
            return tab;
        }

        private TextBox AgregarCampo(Control padre, string etiqueta, int x, int y, int ancho)
        {
            Label lbl = new Label { Text = etiqueta, Location = new Point(x, y + 4), AutoSize = true };
            TextBox txt = new TextBox { Location = new Point(x + 95, y), Width = ancho };
            padre.Controls.Add(lbl);
            padre.Controls.Add(txt);
            return txt;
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
                Log("[CLIENTE] Conectado a " + txtHost.Text + ":" + puerto);

                _ = Task.Run(() => EscucharServidorAsync());

                // Esperar un instante la bienvenida y mandar el nombre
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
                    BeginInvoke(new Action(() =>
                    {
                        Log("[SERVIDOR]\r\n" + texto.TrimEnd());
                        if (texto.Contains("Pregunta:") || texto.Contains("Juego terminado") || texto.Contains("Correcto") || texto.Contains("Incorrecto"))
                        {
                            txtPreguntaActual.Text = texto.Replace("\n", Environment.NewLine);
                        }
                    }));
                }
            }
            catch
            {
                // Conexión cerrada
            }
            finally
            {
                if (!IsDisposed)
                {
                    BeginInvoke(new Action(CerrarConexion));
                }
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
            }
        }

        private void Log(string linea)
        {
            txtConsola.AppendText(linea + Environment.NewLine);
        }
    }
}