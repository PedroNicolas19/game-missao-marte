package br.unifor.missaomarte.servidor.erro;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Converte toda exceção em uma resposta ProblemDetail (RFC 9457):
 * {"type", "title", "status", "detail"} e, nos erros de validação, a lista "erros"
 * com o campo e a mensagem de cada problema.
 *
 * Nenhuma resposta traz a mensagem técnica da exceção, o stack trace, SQL ou o
 * valor recebido: o cliente vê só um texto pensado para o jogador.
 */
@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler(NomeEmUsoException.class)
    ProblemDetail nomeEmUso(NomeEmUsoException e) {
        return problema(HttpStatus.CONFLICT, "Nome em uso", e.getMessage());
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    ProblemDetail credenciaisInvalidas(CredenciaisInvalidasException e) {
        return problema(HttpStatus.UNAUTHORIZED, "Credenciais inválidas", e.getMessage());
    }

    /** Qualquer erro inesperado: registra no log do servidor e devolve só um texto genérico. */
    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception e) {
        LOG.error("Erro inesperado ao atender a requisição", e);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
                "Ocorreu um erro no servidor. Tente novamente mais tarde.");
    }

    /** @Valid no corpo: um item em "erros" para cada campo com problema. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders cabecalhos, HttpStatusCode status, WebRequest requisicao) {
        List<ErroDeCampo> erros = new ArrayList<>();
        for (FieldError campo : e.getBindingResult().getFieldErrors()) {
            erros.add(new ErroDeCampo(campo.getField(), mensagemOuPadrao(campo.getDefaultMessage())));
        }
        return validacao(erros);
    }

    /** Restrições nos parâmetros da URL (página e tamanho do histórico). */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException e,
            HttpHeaders cabecalhos, HttpStatusCode status, WebRequest requisicao) {
        List<ErroDeCampo> erros = new ArrayList<>();
        e.getParameterValidationResults().forEach(resultado -> {
            String nome = resultado.getMethodParameter().getParameterName();
            resultado.getResolvableErrors().forEach(erro -> erros.add(
                    new ErroDeCampo(nome == null ? "parametro" : nome, mensagemOuPadrao(erro.getDefaultMessage()))));
        });
        return validacao(erros);
    }

    /**
     * JSON malformado ou valor que não cabe no tipo (por exemplo, dificuldade
     * "IMPOSSIVEL" ou pontuação "abc"). Diz qual campo, mas não repete o valor
     * nem a mensagem do Jackson.
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException e,
            HttpHeaders cabecalhos, HttpStatusCode status, WebRequest requisicao) {
        String campo = campoDoErro(e);
        if (campo == null) {
            ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Requisição inválida",
                    "O corpo da requisição não é um JSON válido.");
            return ResponseEntity.badRequest().body(problema);
        }
        return validacao(List.of(new ErroDeCampo(campo, "Valor não aceito para este campo.")));
    }

    private static String campoDoErro(HttpMessageNotReadableException e) {
        if (e.getCause() instanceof JacksonException jackson && !jackson.getPath().isEmpty()) {
            return jackson.getPath().get(jackson.getPath().size() - 1).getPropertyName(); // pode ser null
        }
        return null;
    }

    private static ResponseEntity<Object> validacao(List<ErroDeCampo> recebidos) {
        // Ordem estável: o primeiro erro mostrado no jogo é sempre o mesmo para a mesma requisição.
        List<ErroDeCampo> erros = new ArrayList<>(recebidos);
        erros.sort(Comparator.comparing(ErroDeCampo::campo).thenComparing(ErroDeCampo::mensagem));
        ProblemDetail problema = problema(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "Um ou mais campos são inválidos.");
        problema.setProperty("erros", erros);
        return ResponseEntity.badRequest().body(problema);
    }

    private static ProblemDetail problema(HttpStatus status, String titulo, String detalhe) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(status, detalhe);
        problema.setTitle(titulo);
        return problema;
    }

    private static String mensagemOuPadrao(String mensagem) {
        return mensagem == null ? "Valor inválido." : mensagem;
    }
}
