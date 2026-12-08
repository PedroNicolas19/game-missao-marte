package br.unifor.missaomarte.gdx;

/**
 * Conta o tempo de uma tecla segurada: espera um atraso inicial e depois avisa
 * a cada intervalo que a ação deve ser repetida. Cada aviso vira um turno
 * completo na tela, como se o jogador tivesse apertado a tecla de novo.
 *
 * Sem libGDX, para ser testada só com números.
 */
final class RepeticaoDeTecla {

    static final float ATRASO = 0.28f;
    static final float INTERVALO = 0.14f;

    private final float atraso;
    private final float intervalo;
    private boolean ativa;
    private boolean repetindo;
    private float acumulado;

    RepeticaoDeTecla() {
        this(ATRASO, INTERVALO);
    }

    RepeticaoDeTecla(float atraso, float intervalo) {
        this.atraso = atraso;
        this.intervalo = intervalo;
    }

    /** A tecla acabou de ser apertada (o primeiro turno já foi feito por quem chamou). */
    void iniciar() {
        ativa = true;
        repetindo = false;
        acumulado = 0f;
    }

    void parar() {
        ativa = false;
    }

    boolean isAtiva() {
        return ativa;
    }

    /**
     * Passa o tempo do quadro.
     *
     * @return true se a ação deve ser repetida agora (no máximo uma vez por chamada)
     */
    boolean atualizar(float delta) {
        if (!ativa) {
            return false;
        }
        acumulado += delta;
        float limite = repetindo ? intervalo : atraso;
        if (acumulado < limite) {
            return false;
        }
        acumulado -= limite;
        if (acumulado >= intervalo) {
            // quadro muito longo (janela travou): não acumula repetições atrasadas
            acumulado = 0f;
        }
        repetindo = true;
        return true;
    }
}
