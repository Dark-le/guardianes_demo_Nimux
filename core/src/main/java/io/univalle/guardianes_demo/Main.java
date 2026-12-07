package io.univalle.guardianes_demo;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;


public class Main extends ApplicationAdapter {

    // =====================================================
    // TAMAÑO DEL MUNDO
    // =====================================================
    private static final int ANCHO_MUNDO = 1820;
    private static final int ALTO_MUNDO = 1040;

    // =====================================================
    // ESTADOS DEL JUEGO  (NUEVO)
    // =====================================================
    private enum Estado {
        JUGANDO,
        NIVEL_COMPLETADO,
        VICTORIA,
        GAME_OVER
    }

    private Estado estado = Estado.JUGANDO;
    private float tiempoEstado = 0f;      // tiempo transcurrido en el estado actual

    // =====================================================
    // NIVELES  (NUEVO)
    // =====================================================
    private static final int TOTAL_NIVELES = 3;
    private int nivelActual = 1;
    private String mensajeNivel = "";
    private float tiempoNivel = 0f;       // tiempo desde que empezó el nivel

    // Poner en false antes de entregar el juego
    // En escritorio: tecla N = saltar al siguiente nivel
    private static final boolean DEBUG_ATAJOS = true;

    // =====================================================
    // OBJETOS DE DIBUJO
    // =====================================================
    private SpriteBatch batch;
    private OrthographicCamera camera;
    private FitViewport viewport;

    // =====================================================
    // AUDIO
    // =====================================================
    private Music musicaFondo;
    private Sound sonidoSalto;
    private Sound sonidoMoneda;
    private Sound sonidoDano;

    // =====================================================
    // HUD, MONEDAS, PELIGROS Y META
    // =====================================================
    private static final float ESCALA_TEXTO = 3f;

    private BitmapFont font;
    private Texture texturaMoneda;
    private Texture texturaPeligro;
    private Texture texturaMeta;      // NUEVO
    private Texture texturaBlanca;    // NUEVO (para oscurecer la pantalla)

    private Array<Rectangle> monedas;
    private Array<Rectangle> peligros;
    private Rectangle meta;           // NUEVO

    private int puntaje = 0;
    private int vidas = 5;
    private static final int VIDAS_INICIALES = 5;

    private float tiempoInvulnerable = 0f;
    private static final float DURACION_INVULNERABLE = 1.5f;

    private Rectangle rectJugador = new Rectangle();
    private Rectangle rectDano = new Rectangle();   // NUEVO: hitbox más pequeña para los pinchos

    // =====================================================
    // RECURSOS GRÁFICOS
    // =====================================================
    private Texture fondo;

    private Texture[] personajeWalk;
    private Texture[] personajeJump;
    private Texture[] personajeCrouch;

    private Texture[] bloques;

    private Texture personajeActual;

    // -----------------------------------------------------
    // Botones táctiles
    // -----------------------------------------------------
    private Texture btnIzquierdaActivo;
    private Texture btnIzquierdaInactivo;
    private Texture btnDerechaActivo;
    private Texture btnDerechaInactivo;
    private Texture btnArribaActivo;
    private Texture btnArribaInactivo;
    private Texture btnAbajoActivo;
    private Texture btnAbajoInactivo;

    private Rectangle rectBtnIzquierda;
    private Rectangle rectBtnDerecha;
    private Rectangle rectBtnArriba;
    private Rectangle rectBtnAbajo;

    private boolean botonIzquierdaActivo = false;
    private boolean botonDerechaActivo = false;
    private boolean botonArribaActivo = false;
    private boolean botonAbajoActivo = false;

    private boolean arribaPresionadoAnterior = false;
    private Vector3 tempCoords = new Vector3();

    // =====================================================
    // POSICIÓN Y TAMAÑO DEL PERSONAJE
    // =====================================================
    private static final float POS_X_INICIAL = 150;
    private static final float POS_Y_INICIAL = 370;   // altura del suelo

    private float posXPersonaje = POS_X_INICIAL;
    private float posYPersonaje = POS_Y_INICIAL;

    private float ancho = 80;
    private float altoNormal = 90;
    private float altoCrouch = 90;

    private float velocidadMovimiento = 200f;

    // =====================================================
    // CONSTANTES DE FÍSICA
    // =====================================================
    private static final float GRAVEDAD = -1000f;
    private static final float VELOCIDAD_SALTO = 450f;

    // =====================================================
    // CONTROL DE SALTO (con DOBLE SALTO)
    // =====================================================
    private static final int MAX_SALTOS = 2;     // NUEVO
    private int saltosRestantes = MAX_SALTOS;    // NUEVO

    private boolean estaSaltando = false;
    private float velocidadY = 0f;

    // =====================================================
    // CONTROL DE AGACHARSE
    // =====================================================
    private boolean estaAgachado = false;

    // =====================================================
    // CONTROL DE MOVIMIENTO
    // =====================================================
    private boolean seEstaMoviendo = false;
    private boolean mirandoDerecha = true;

    // =====================================================
    // ANIMACIÓN
    // =====================================================
    private int frameActual = 0;

    private float tiempoAnimacion = 0;
    private float tiempoEntreFrames = 0.15f;

    private int jumpFrameIndex = 0;
    private int crouchFrameIndex = 0;

    // =====================================================
    // PLATAFORMAS
    // =====================================================
    private static final float TAM_BLOQUE = 50f;
    private static final float TAM_PINCHO = 60f;

    // Todas las plataformas (fijas y móviles) viven en estas dos listas,
    // así la colisión funciona igual para todas.
    private Array<Rectangle> plataformas;
    private Array<Integer> plataformasTipo;

    // NUEVO: datos extra de movimiento para las plataformas móviles
    private Array<PlataformaMovil> plataformasMoviles;

    private static class PlataformaMovil {
        final Rectangle rect;       // el mismo Rectangle que está en "plataformas"
        final boolean horizontal;   // true = izquierda/derecha, false = arriba/abajo
        final float baseX, baseY;   // posición central del recorrido
        final float amplitud;       // cuánto se aleja del centro (en unidades)
        final float velocidad;      // rapidez de oscilación (rad/s)
        final float fase;           // desfase inicial

        PlataformaMovil(Rectangle rect, boolean horizontal,
                        float amplitud, float velocidad, float fase) {
            this.rect = rect;
            this.horizontal = horizontal;
            this.baseX = rect.x;
            this.baseY = rect.y;
            this.amplitud = amplitud;
            this.velocidad = velocidad;
            this.fase = fase;
        }
    }

    // =====================================================
    // CREATE
    // =====================================================
    @Override
    public void create() {

        batch = new SpriteBatch();

        camera = new OrthographicCamera();

        viewport = new FitViewport(ANCHO_MUNDO, ALTO_MUNDO, camera);
        viewport.apply();

        camera.position.set(ANCHO_MUNDO / 2f, ALTO_MUNDO / 2f, 0);
        camera.update();

        fondo = new Texture("fondo.png");

        // ---------------------------------------------
        // Animación caminar
        // ---------------------------------------------
        personajeWalk = new Texture[4];
        personajeWalk[0] = new Texture("characters/player/guardian/walk/walk_1.png");
        personajeWalk[1] = new Texture("characters/player/guardian/walk/walk_2.png");
        personajeWalk[2] = new Texture("characters/player/guardian/walk/walk_3.png");
        personajeWalk[3] = new Texture("characters/player/guardian/walk/walk_4.png");

        // ---------------------------------------------
        // Animación salto
        // ---------------------------------------------
        personajeJump = new Texture[3];
        personajeJump[0] = new Texture("characters/player/guardian/jump/jump_1.png");
        personajeJump[1] = new Texture("characters/player/guardian/jump/jump_2.png");
        personajeJump[2] = new Texture("characters/player/guardian/jump/jump_3.png");

        // ---------------------------------------------
        // Animación agacharse
        // ---------------------------------------------
        personajeCrouch = new Texture[2];
        personajeCrouch[0] = new Texture("characters/player/guardian/crouch/crouch_1.png");
        personajeCrouch[1] = new Texture("characters/player/guardian/crouch/crouch_2.png");

        // ---------------------------------------------
        // Texturas de bloques
        // ---------------------------------------------
        bloques = new Texture[4];
        bloques[0] = new Texture("blocks/block_1.png");
        bloques[1] = new Texture("blocks/block_2.png");
        bloques[2] = new Texture("blocks/block_3.png");
        bloques[3] = new Texture("blocks/block_4.png");

        personajeActual = personajeWalk[0];

        // ---------------------------------------------
        // Botones táctiles
        // ---------------------------------------------
        btnIzquierdaActivo = new Texture("buttons/izquierda_activo.png");
        btnIzquierdaInactivo = new Texture("buttons/izquierda_inactivo.png");
        btnDerechaActivo = new Texture("buttons/derecha_activo.png");
        btnDerechaInactivo = new Texture("buttons/derecha_inactivo.png");
        btnArribaActivo = new Texture("buttons/arriba_activo.png");
        btnArribaInactivo = new Texture("buttons/arriba_inactivo.png");
        btnAbajoActivo = new Texture("buttons/abajo_activo.png");
        btnAbajoInactivo = new Texture("buttons/abajo_inactivo.png");

        rectBtnIzquierda = new Rectangle(80, 80, 160, 160);
        rectBtnDerecha = new Rectangle(280, 80, 160, 160);
        rectBtnAbajo = new Rectangle(1360, 80, 160, 160);
        rectBtnArriba = new Rectangle(1560, 240, 160, 160);

        // ---------------------------------------------
        // Audio (archivos en assets/audio/)
        // ---------------------------------------------
        musicaFondo = Gdx.audio.newMusic(Gdx.files.internal("audio/musica_fondo.ogg"));
        musicaFondo.setLooping(true);
        musicaFondo.setVolume(0.4f);
        musicaFondo.play();

        sonidoSalto = Gdx.audio.newSound(Gdx.files.internal("audio/salto.wav"));
        sonidoMoneda = Gdx.audio.newSound(Gdx.files.internal("audio/moneda.wav"));
        sonidoDano = Gdx.audio.newSound(Gdx.files.internal("audio/dano.wav"));

        // ---------------------------------------------
        // Fuente y texturas generadas por código
        // ---------------------------------------------
        font = new BitmapFont();
        font.getData().setScale(ESCALA_TEXTO);
        // Suaviza el texto al escalarlo
        font.getRegion().getTexture().setFilter(
            Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);

        texturaMoneda = crearTexturaMoneda();
        texturaPeligro = crearTexturaPeligro();
        texturaMeta = crearTexturaMeta();
        texturaBlanca = crearTexturaBlanca();

        // Empezar en el nivel 1
        reiniciarJuego();
    }

    // =====================================================
    // TEXTURAS GENERADAS POR CÓDIGO
    // =====================================================
    private Texture crearTexturaMoneda() {
        Pixmap pm = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        pm.setColor(0.85f, 0.6f, 0f, 1f);
        pm.fillCircle(32, 32, 30);
        pm.setColor(1f, 0.85f, 0.1f, 1f);
        pm.fillCircle(32, 32, 22);
        Texture t = new Texture(pm);
        pm.dispose();
        return t;
    }

    private Texture crearTexturaPeligro() {
        Pixmap pm = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        pm.setColor(0.85f, 0.1f, 0.1f, 1f);
        pm.fillTriangle(0, 63, 32, 0, 63, 63);
        Texture t = new Texture(pm);
        pm.dispose();
        return t;
    }

    // NUEVO: bandera de meta (mástil + bandera verde)
    private Texture crearTexturaMeta() {
        Pixmap pm = new Pixmap(64, 128, Pixmap.Format.RGBA8888);
        pm.setColor(0.8f, 0.8f, 0.8f, 1f);          // mástil
        pm.fillRectangle(8, 0, 6, 128);
        pm.setColor(0.1f, 0.8f, 0.2f, 1f);          // bandera
        pm.fillTriangle(14, 4, 14, 64, 62, 34);
        Texture t = new Texture(pm);
        pm.dispose();
        return t;
    }

    // NUEVO: textura blanca de 1x1 para oscurecer la pantalla
    private Texture crearTexturaBlanca() {
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        Texture t = new Texture(pm);
        pm.dispose();
        return t;
    }

    // =====================================================
    // FUNCIONES AYUDANTES PARA CONSTRUIR NIVELES  (NUEVO)
    // =====================================================

    // x: borde izquierdo | yArriba: altura de la SUPERFICIE de la plataforma
    // bloques: cuántos bloques de ancho (cada uno mide 50)
    // tipo: 0 a 3 (block_1 a block_4)
    private void agregarPlataforma(float x, float yArriba, int bloquesAncho, int tipo) {
        plataformas.add(new Rectangle(x, yArriba - TAM_BLOQUE, bloquesAncho * TAM_BLOQUE, TAM_BLOQUE));
        plataformasTipo.add(tipo);
    }

    // x / yArriba: posición CENTRAL del recorrido
    // horizontal: true = va y viene de lado | false = sube y baja
    // amplitud: distancia máxima desde el centro | velocidad: rad/s (1 a 1.5 es tranquilo)
    private void agregarPlataformaMovil(float x, float yArriba, int bloquesAncho, int tipo,
                                        boolean horizontal, float amplitud, float velocidad) {
        Rectangle r = new Rectangle(x, yArriba - TAM_BLOQUE, bloquesAncho * TAM_BLOQUE, TAM_BLOQUE);
        plataformas.add(r);
        plataformasTipo.add(tipo);
        plataformasMoviles.add(new PlataformaMovil(r, horizontal, amplitud, velocidad, 0f));
    }

    private void agregarMoneda(float x, float y) {
        monedas.add(new Rectangle(x, y, 40, 40));
    }

    // Pinchos pegados al suelo. "cantidad" = cuántos pinchos seguidos (cada uno mide 60 de ancho)
    private void agregarPinchos(float x, int cantidad) {
        peligros.add(new Rectangle(x, POS_Y_INICIAL, cantidad * TAM_PINCHO, 45));
    }

    private void crearMeta(float x, float y) {
        meta = new Rectangle(x, y, 60, 100);
    }

    // =====================================================
    // CONSTRUCCIÓN DE NIVELES  (NUEVO)
    // Aquí puedes editar posiciones, añadir o quitar cosas.
    // Referencia de alcance del personaje:
    //   - salto simple: sube ~100 unidades y avanza ~180
    //   - doble salto:  sube ~200 unidades y avanza ~270
    // =====================================================
    private void cargarNivel(int numero) {

        nivelActual = numero;

        plataformas = new Array<>();
        plataformasTipo = new Array<>();
        plataformasMoviles = new Array<>();
        monedas = new Array<>();
        peligros = new Array<>();
        meta = null;

        switch (numero) {
            case 1:
                construirNivel1();
                break;
            case 2:
                construirNivel2();
                break;
            default:
                construirNivel3();
                break;
        }

        // Colocar al personaje en el inicio del nivel
        reaparecer();
        tiempoInvulnerable = 0;
        tiempoNivel = 0;
        mirandoDerecha = true;

        estado = Estado.JUGANDO;
        tiempoEstado = 0;
    }

    // ---------------- NIVEL 1: escalera + doble salto ----------------
    private void construirNivel1() {

        mensajeNivel = "NIVEL 1 - Llega a la bandera. Pulsa saltar dos veces para el doble salto";

        agregarPinchos(560, 1);
        agregarPinchos(1000, 2);

        agregarPlataforma(700, 440, 3, 0);
        agregarPlataforma(920, 500, 3, 1);
        agregarPlataforma(1140, 610, 3, 2);   // requiere doble salto desde la anterior

        agregarMoneda(330, 380);
        agregarMoneda(430, 380);
        agregarMoneda(570, 490);              // sobre el pincho
        agregarMoneda(750, 450);
        agregarMoneda(990, 510);
        agregarMoneda(1170, 620);

        crearMeta(1230, 610);
    }

    // ---------------- NIVEL 2: cruzar los pinchos con plataformas móviles ----------------
    private void construirNivel2() {

        mensajeNivel = "NIVEL 2 - Cruza los pinchos usando las plataformas moviles";

        agregarPinchos(330, 1);
        agregarPinchos(620, 11);              // campo de pinchos: de 620 a 1280

        agregarPlataforma(520, 440, 2, 3);                                  // salida
        agregarPlataformaMovil(740, 440, 2, 0, true, 100, 1.2f);            // va de lado
        agregarPlataforma(980, 500, 2, 1);                                  // descanso
        agregarPlataformaMovil(1130, 530, 2, 2, false, 60, 1.5f);           // sube y baja
        agregarPlataforma(1400, 450, 3, 3);                                 // plataforma final

        agregarMoneda(335, 490);
        agregarMoneda(560, 450);
        agregarMoneda(760, 510);
        agregarMoneda(1020, 510);
        agregarMoneda(1160, 620);
        agregarMoneda(1350, 380);
        agregarMoneda(1500, 460);

        crearMeta(1470, 450);
    }

    // ---------------- NIVEL 3: el gran desafío ----------------
    private void construirNivel3() {

        mensajeNivel = "NIVEL 3 - El gran desafio";

        agregarPinchos(240, 1);
        agregarPinchos(440, 4);               // 440 a 680
        agregarPinchos(900, 6);               // 900 a 1260

        agregarPlataforma(340, 440, 2, 0);                                  // salida
        agregarPlataformaMovil(520, 450, 2, 1, true, 60, 1.3f);             // sobre 1er campo
        agregarPlataforma(700, 480, 3, 2);                                  // descanso
        agregarPlataformaMovil(930, 500, 2, 3, false, 60, 1.4f);            // sube y baja
        agregarPlataformaMovil(1110, 620, 2, 0, true, 50, 1.2f);            // sobre 2do campo
        agregarPlataforma(1320, 450, 2, 1);                                 // escalera final
        agregarPlataforma(1460, 530, 2, 2);
        agregarPlataforma(1600, 610, 3, 3);                                 // meta

        agregarMoneda(245, 490);
        agregarMoneda(360, 450);
        agregarMoneda(520, 520);
        agregarMoneda(760, 490);
        agregarMoneda(960, 620);
        agregarMoneda(1110, 690);
        agregarMoneda(1350, 460);
        agregarMoneda(1490, 540);

        crearMeta(1680, 610);
    }

    // =====================================================
    // REINICIAR / REAPARECER  (NUEVO)
    // =====================================================

    // Empieza una partida nueva desde el nivel 1
    private void reiniciarJuego() {
        vidas = VIDAS_INICIALES;
        puntaje = 0;
        cargarNivel(1);
    }

    // Coloca al personaje en el punto de inicio del nivel
    private void reaparecer() {
        posXPersonaje = POS_X_INICIAL;
        posYPersonaje = POS_Y_INICIAL;
        velocidadY = 0;
        estaSaltando = false;
        saltosRestantes = MAX_SALTOS;
        personajeActual = personajeWalk[0];
    }

    // =====================================================
    // CICLO PRINCIPAL DEL JUEGO
    // =====================================================
    @Override
    public void render() {

        float deltaTime = Gdx.graphics.getDeltaTime();

        switch (estado) {

            case JUGANDO:
                handleInput(deltaTime);
                updatePlataformasMoviles(deltaTime);
                updatePhysics(deltaTime);
                updateAnimation(deltaTime);
                updateJuego(deltaTime);

                if (DEBUG_ATAJOS && Gdx.input.isKeyJustPressed(Input.Keys.N)) {
                    completarNivel();
                }
                break;

            case NIVEL_COMPLETADO:
                limpiarBotones();
                tiempoEstado += deltaTime;
                if (tiempoEstado >= 2.5f) {
                    cargarNivel(nivelActual + 1);
                }
                break;

            case VICTORIA:
            case GAME_OVER:
                limpiarBotones();
                tiempoEstado += deltaTime;
                // Pequeña espera para no reiniciar sin querer
                if (tiempoEstado > 0.8f && seSolicitaReinicio()) {
                    reiniciarJuego();
                }
                break;
        }

        dibujar();
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
    }

    @Override
    public void pause() {
        if (musicaFondo != null) {
            musicaFondo.pause();
        }
    }

    @Override
    public void resume() {
        if (musicaFondo != null && !musicaFondo.isPlaying()) {
            musicaFondo.play();
        }
    }

    // Apaga los botones táctiles (se usa cuando no se está jugando)
    private void limpiarBotones() {
        botonIzquierdaActivo = false;
        botonDerechaActivo = false;
        botonArribaActivo = false;
        botonAbajoActivo = false;
        // true: evita que un toque sobre el botón de saltar, al reiniciar, cuente como salto
        arribaPresionadoAnterior = true;
    }

    private boolean seSolicitaReinicio() {
        return Gdx.input.justTouched()
            || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
            || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
    }

    // =====================================================
    // PLATAFORMAS MÓVILES  (NUEVO)
    // Mueve las plataformas y "arrastra" al personaje si está encima.
    // =====================================================
    private void updatePlataformasMoviles(float deltaTime) {

        tiempoNivel += deltaTime;

        float centroJugador = posXPersonaje + (ancho / 2);

        for (int i = 0; i < plataformasMoviles.size; i++) {

            PlataformaMovil pm = plataformasMoviles.get(i);
            Rectangle r = pm.rect;

            // ¿El personaje estaba parado sobre esta plataforma?
            float superficieAntes = r.y + r.height;

            boolean jugadorEncima =
                !estaSaltando
                    && centroJugador >= r.x
                    && centroJugador <= r.x + r.width
                    && Math.abs(posYPersonaje - superficieAntes) < 2;

            float xAntes = r.x;
            float yAntes = r.y;

            // Movimiento senoidal: va y viene suavemente
            float desplazamiento =
                MathUtils.sin(tiempoNivel * pm.velocidad + pm.fase) * pm.amplitud;

            if (pm.horizontal) {
                r.x = pm.baseX + desplazamiento;
            } else {
                r.y = pm.baseY + desplazamiento;
            }

            // Si estaba encima, se mueve con la plataforma
            if (jugadorEncima) {
                posXPersonaje += (r.x - xAntes);
                posYPersonaje += (r.y - yAntes);
            }
        }

        posXPersonaje = MathUtils.clamp(posXPersonaje, 0, ANCHO_MUNDO - ancho);
    }

    // =====================================================
    // LÓGICA DE MONEDAS, PELIGROS Y META
    // =====================================================
    private void updateJuego(float deltaTime) {

        rectJugador.set(posXPersonaje, posYPersonaje, ancho, altoNormal);

        // Hitbox reducida para los pinchos (más justa para el jugador)
        rectDano.set(posXPersonaje + 15, posYPersonaje, ancho - 30, altoNormal - 10);

        if (tiempoInvulnerable > 0) {
            tiempoInvulnerable -= deltaTime;
        }

        // ---------------- Monedas ----------------
        for (int i = monedas.size - 1; i >= 0; i--) {
            if (rectJugador.overlaps(monedas.get(i))) {
                monedas.removeIndex(i);
                puntaje += 10;
                sonidoMoneda.play(0.8f);
            }
        }

        // ---------------- Peligros ----------------
        if (tiempoInvulnerable <= 0) {
            for (int i = 0; i < peligros.size; i++) {
                if (rectDano.overlaps(peligros.get(i))) {
                    recibirDano();
                    break;
                }
            }
        }

        // Si murió definitivamente, no seguir evaluando
        if (estado != Estado.JUGANDO) {
            return;
        }

        // ---------------- Meta ----------------
        if (meta != null && rectJugador.overlaps(meta)) {
            completarNivel();
        }
    }

    private void recibirDano() {

        vidas--;
        sonidoDano.play(1f);

        if (vidas <= 0) {
            // GAME OVER
            estado = Estado.GAME_OVER;
            tiempoEstado = 0;
            return;
        }

        // Todavía quedan vidas: volver al inicio del nivel con invulnerabilidad
        reaparecer();
        tiempoInvulnerable = DURACION_INVULNERABLE;
    }

    private void completarNivel() {

        puntaje += 100;
        sonidoMoneda.play(1f);
        tiempoEstado = 0;

        if (nivelActual >= TOTAL_NIVELES) {
            estado = Estado.VICTORIA;
        } else {
            estado = Estado.NIVEL_COMPLETADO;
        }
    }

    // =====================================================
    // DIBUJAR
    // =====================================================
    private void dibujar() {

        ScreenUtils.clear(0.15f, 0.15f, 0.2f, 1f);

        camera.update();
        batch.setProjectionMatrix(camera.combined);

        batch.begin();

        // Fondo
        batch.draw(fondo, 0, 0, ANCHO_MUNDO, ALTO_MUNDO);

        // Plataformas: se dibujan repitiendo bloques de 50 de ancho
        for (int i = 0; i < plataformas.size; i++) {

            Rectangle plataforma = plataformas.get(i);
            int tipo = plataformasTipo.get(i);

            for (float tx = plataforma.x;
                 tx < plataforma.x + plataforma.width - 1;
                 tx += TAM_BLOQUE) {

                batch.draw(bloques[tipo], tx, plataforma.y, TAM_BLOQUE, plataforma.height);
            }
        }

        // Pinchos: se repiten cada 60 de ancho
        for (int i = 0; i < peligros.size; i++) {

            Rectangle p = peligros.get(i);

            for (float tx = p.x; tx < p.x + p.width - 1; tx += TAM_PINCHO) {
                batch.draw(texturaPeligro, tx, p.y, TAM_PINCHO, p.height);
            }
        }

        // Monedas
        for (int i = 0; i < monedas.size; i++) {
            Rectangle m = monedas.get(i);
            batch.draw(texturaMoneda, m.x, m.y, m.width, m.height);
        }

        // Meta
        if (meta != null) {
            batch.draw(texturaMeta, meta.x, meta.y, meta.width, meta.height);
        }

        // Personaje
        float altoActual = estaAgachado ? altoCrouch : altoNormal;

        // Parpadeo mientras es invulnerable
        boolean dibujarPersonaje = true;
        if (tiempoInvulnerable > 0 && estado == Estado.JUGANDO) {
            dibujarPersonaje = ((int) (tiempoInvulnerable * 10)) % 2 == 0;
        }

        if (dibujarPersonaje) {
            batch.draw(
                personajeActual,
                posXPersonaje,
                posYPersonaje,
                ancho,
                altoActual,
                0,
                0,
                personajeActual.getWidth(),
                personajeActual.getHeight(),
                !mirandoDerecha,
                false
            );
        }

        // Botones táctiles
        batch.draw(botonIzquierdaActivo ? btnIzquierdaActivo : btnIzquierdaInactivo, rectBtnIzquierda.x, rectBtnIzquierda.y, rectBtnIzquierda.width, rectBtnIzquierda.height);
        batch.draw(botonDerechaActivo ? btnDerechaActivo : btnDerechaInactivo, rectBtnDerecha.x, rectBtnDerecha.y, rectBtnDerecha.width, rectBtnDerecha.height);
        batch.draw(botonAbajoActivo ? btnAbajoActivo : btnAbajoInactivo, rectBtnAbajo.x, rectBtnAbajo.y, rectBtnAbajo.width, rectBtnAbajo.height);
        batch.draw(botonArribaActivo ? btnArribaActivo : btnArribaInactivo, rectBtnArriba.x, rectBtnArriba.y, rectBtnArriba.width, rectBtnArriba.height);

        // HUD
        font.draw(batch,
            "Nivel " + nivelActual + "/" + TOTAL_NIVELES
                + "     Puntos: " + puntaje
                + "     Vidas: " + vidas,
            40, ALTO_MUNDO - 30);

        // Mensaje de ayuda al empezar el nivel
        if (estado == Estado.JUGANDO && tiempoNivel < 6f) {
            dibujarTextoCentrado(mensajeNivel, ALTO_MUNDO - 110, 2.2f, Color.YELLOW);
        }

        // Pantallas superpuestas
        dibujarPantallasFinales();

        batch.end();
    }

    // Texto centrado horizontalmente en el mundo
    private void dibujarTextoCentrado(String texto, float y, float escala, Color color) {
        font.getData().setScale(escala);
        font.setColor(color);
        font.draw(batch, texto, 0, y, ANCHO_MUNDO, Align.center, false);
        // Restaurar valores normales
        font.getData().setScale(ESCALA_TEXTO);
        font.setColor(Color.WHITE);
    }

    // NUEVO: nivel completado, victoria y game over
    private void dibujarPantallasFinales() {

        if (estado == Estado.JUGANDO) {
            return;
        }

        // Oscurecer toda la pantalla
        batch.setColor(0f, 0f, 0f, 0.65f);
        batch.draw(texturaBlanca, 0, 0, ANCHO_MUNDO, ALTO_MUNDO);
        batch.setColor(1f, 1f, 1f, 1f);

        float centroY = ALTO_MUNDO / 2f;

        if (estado == Estado.NIVEL_COMPLETADO) {

            dibujarTextoCentrado("NIVEL " + nivelActual + " COMPLETADO", centroY + 80, 5f, Color.GREEN);
            dibujarTextoCentrado("Puntos: " + puntaje, centroY - 20, 3f, Color.WHITE);
            dibujarTextoCentrado("Preparando el siguiente nivel...", centroY - 100, 2.2f, Color.LIGHT_GRAY);

        } else if (estado == Estado.VICTORIA) {

            dibujarTextoCentrado("VICTORIA", centroY + 140, 7f, Color.GOLD);
            dibujarTextoCentrado("Completaste los " + TOTAL_NIVELES + " niveles", centroY + 20, 3f, Color.WHITE);
            dibujarTextoCentrado("Puntaje final: " + puntaje, centroY - 50, 3.5f, Color.YELLOW);
            if (tiempoEstado > 0.8f) {
                dibujarTextoCentrado("Toca la pantalla o pulsa ENTER para jugar de nuevo", centroY - 160, 2.2f, Color.LIGHT_GRAY);
            }

        } else if (estado == Estado.GAME_OVER) {

            dibujarTextoCentrado("GAME OVER", centroY + 140, 7f, Color.RED);
            dibujarTextoCentrado("Llegaste al nivel " + nivelActual, centroY + 20, 3f, Color.WHITE);
            dibujarTextoCentrado("Puntaje: " + puntaje, centroY - 50, 3.5f, Color.YELLOW);
            if (tiempoEstado > 0.8f) {
                dibujarTextoCentrado("Toca la pantalla o pulsa ENTER para reintentar", centroY - 160, 2.2f, Color.LIGHT_GRAY);
            }
        }
    }

    // =====================================================
    // ENTRADAS (TECLADO Y PANTALLA TÁCTIL)
    // =====================================================
    private void handleInput(float deltaTime) {

        seEstaMoviendo = false;
        estaAgachado = false;

        botonIzquierdaActivo = false;
        botonDerechaActivo = false;
        botonArribaActivo = false;
        botonAbajoActivo = false;

        // Multi-touch de hasta 10 dedos
        for (int i = 0; i < 10; i++) {
            if (Gdx.input.isTouched(i)) {
                tempCoords.set(Gdx.input.getX(i), Gdx.input.getY(i), 0);
                viewport.unproject(tempCoords);

                if (rectBtnIzquierda.contains(tempCoords.x, tempCoords.y)) {
                    botonIzquierdaActivo = true;
                }
                if (rectBtnDerecha.contains(tempCoords.x, tempCoords.y)) {
                    botonDerechaActivo = true;
                }
                if (rectBtnArriba.contains(tempCoords.x, tempCoords.y)) {
                    botonArribaActivo = true;
                }
                if (rectBtnAbajo.contains(tempCoords.x, tempCoords.y)) {
                    botonAbajoActivo = true;
                }
            }
        }

        boolean moverIzq = Gdx.input.isKeyPressed(Input.Keys.LEFT) || botonIzquierdaActivo;
        boolean moverDer = Gdx.input.isKeyPressed(Input.Keys.RIGHT) || botonDerechaActivo;
        boolean agacharsePresionado = Gdx.input.isKeyPressed(Input.Keys.DOWN) || botonAbajoActivo;

        boolean saltarJustPressed = Gdx.input.isKeyJustPressed(Input.Keys.UP) || (botonArribaActivo && !arribaPresionadoAnterior);

        arribaPresionadoAnterior = botonArribaActivo;

        // 1. Mover a la izquierda
        if (moverIzq) {
            posXPersonaje -= velocidadMovimiento * deltaTime;
            seEstaMoviendo = true;
            mirandoDerecha = false;
        }

        // 2. Mover a la derecha
        if (moverDer) {
            posXPersonaje += velocidadMovimiento * deltaTime;
            seEstaMoviendo = true;
            mirandoDerecha = true;
        }

        // Evitar que salga del mundo
        posXPersonaje = MathUtils.clamp(posXPersonaje, 0, ANCHO_MUNDO - ancho);

        // 3. Saltar (ahora permite DOBLE SALTO)
        if (saltarJustPressed && saltosRestantes > 0) {

            estaSaltando = true;
            velocidadY = VELOCIDAD_SALTO;
            saltosRestantes--;

            jumpFrameIndex = 0;
            tiempoAnimacion = 0;

            personajeActual = personajeJump[0];

            sonidoSalto.play(0.7f);
        }

        // 4. Agacharse
        if (!estaSaltando && agacharsePresionado) {
            estaAgachado = true;

            crouchFrameIndex = 1;
            tiempoAnimacion = 0;

            personajeActual = personajeCrouch[1];
        }

        // 5. Estado de reposo
        if (!seEstaMoviendo && !estaSaltando && !estaAgachado) {
            frameActual = 0;
            tiempoAnimacion = 0;

            personajeActual = personajeWalk[0];
        }
    }

    // =====================================================
    // FÍSICA Y COLISIONES
    // =====================================================
    private void updatePhysics(float deltaTime) {

        boolean haySueloDebajo = false;

        float centroJugador = posXPersonaje + (ancho / 2);

        for (int i = 0; i < plataformas.size; i++) {

            Rectangle plataforma = plataformas.get(i);

            float parteSuperiorPlataforma = plataforma.y + plataforma.height;

            boolean estaDentroDelAncho =
                centroJugador >= plataforma.x
                    && centroJugador <= plataforma.x + plataforma.width;

            boolean estaSobreLaPlataforma =
                Math.abs(posYPersonaje - parteSuperiorPlataforma) < 2;

            if (estaDentroDelAncho && estaSobreLaPlataforma) {
                haySueloDebajo = true;
                break;
            }
        }

        // Si estaba sobre una plataforma y se queda sin suelo, empieza a caer.
        // Al caer sin saltar solo conserva UN salto extra en el aire.
        if (posYPersonaje > POS_Y_INICIAL && !haySueloDebajo && !estaSaltando) {
            estaSaltando = true;
            saltosRestantes = Math.min(saltosRestantes, MAX_SALTOS - 1);
        }

        if (!estaSaltando) {
            return;
        }

        float posicionAnteriorY = posYPersonaje;

        velocidadY += GRAVEDAD * deltaTime;

        posYPersonaje += velocidadY * deltaTime;

        Rectangle jugador = new Rectangle(
            posXPersonaje,
            posYPersonaje,
            ancho,
            altoNormal
        );

        for (int i = 0; i < plataformas.size; i++) {

            Rectangle plataforma = plataformas.get(i);

            float parteSuperiorPlataforma = plataforma.y + plataforma.height;

            boolean entraPorLaIzquierda = jugador.x + jugador.width > plataforma.x;
            boolean entraPorLaDerecha = jugador.x < plataforma.x + plataforma.width;
            boolean coincideEnX = entraPorLaIzquierda && entraPorLaDerecha;

            boolean estaCayendo = velocidadY <= 0;

            boolean estabaArriba = posicionAnteriorY >= parteSuperiorPlataforma;

            boolean ahoraEstaAbajo = posYPersonaje <= parteSuperiorPlataforma;

            if (coincideEnX
                && estaCayendo
                && estabaArriba
                && ahoraEstaAbajo) {

                posYPersonaje = parteSuperiorPlataforma;

                velocidadY = 0;

                estaSaltando = false;
                saltosRestantes = MAX_SALTOS;   // recupera el doble salto

                jumpFrameIndex = 0;
                tiempoAnimacion = 0;

                personajeActual = personajeWalk[0];

                break;
            }
        }

        // Suelo principal
        if (posYPersonaje < POS_Y_INICIAL) {

            posYPersonaje = POS_Y_INICIAL;

            velocidadY = 0;

            estaSaltando = false;
            saltosRestantes = MAX_SALTOS;       // recupera el doble salto

            personajeActual = personajeWalk[0];
        }
    }

    // =====================================================
    // ANIMACIONES
    // =====================================================
    private void updateAnimation(float deltaTime) {

        if (estaSaltando) {

            tiempoAnimacion += deltaTime;

            if (tiempoAnimacion >= tiempoEntreFrames) {

                tiempoAnimacion = 0;

                if (jumpFrameIndex < personajeJump.length - 1) {
                    jumpFrameIndex++;
                }

                personajeActual = personajeJump[jumpFrameIndex];
            }

        } else if (estaAgachado) {

            tiempoAnimacion += deltaTime;

            if (tiempoAnimacion >= tiempoEntreFrames * 2) {

                tiempoAnimacion = 0;

                crouchFrameIndex = (crouchFrameIndex + 1) % personajeCrouch.length;

                personajeActual = personajeCrouch[crouchFrameIndex];
            }

        } else if (seEstaMoviendo) {

            tiempoAnimacion += deltaTime;

            if (tiempoAnimacion >= tiempoEntreFrames) {

                tiempoAnimacion = 0;

                frameActual = (frameActual + 1) % personajeWalk.length;

                personajeActual = personajeWalk[frameActual];
            }
        }
    }

    // =====================================================
    // LIBERAR MEMORIA
    // =====================================================
    @Override
    public void dispose() {

        batch.dispose();
        fondo.dispose();

        for (Texture texture : personajeWalk) {
            texture.dispose();
        }

        for (Texture texture : personajeJump) {
            texture.dispose();
        }

        for (Texture texture : personajeCrouch) {
            texture.dispose();
        }

        for (Texture texture : bloques) {
            texture.dispose();
        }

        if (btnIzquierdaActivo != null) btnIzquierdaActivo.dispose();
        if (btnIzquierdaInactivo != null) btnIzquierdaInactivo.dispose();
        if (btnDerechaActivo != null) btnDerechaActivo.dispose();
        if (btnDerechaInactivo != null) btnDerechaInactivo.dispose();
        if (btnArribaActivo != null) btnArribaActivo.dispose();
        if (btnArribaInactivo != null) btnArribaInactivo.dispose();
        if (btnAbajoActivo != null) btnAbajoActivo.dispose();
        if (btnAbajoInactivo != null) btnAbajoInactivo.dispose();

        if (musicaFondo != null) musicaFondo.dispose();
        if (sonidoSalto != null) sonidoSalto.dispose();
        if (sonidoMoneda != null) sonidoMoneda.dispose();
        if (sonidoDano != null) sonidoDano.dispose();
        if (font != null) font.dispose();
        if (texturaMoneda != null) texturaMoneda.dispose();
        if (texturaPeligro != null) texturaPeligro.dispose();
        if (texturaMeta != null) texturaMeta.dispose();
        if (texturaBlanca != null) texturaBlanca.dispose();
    }
}
