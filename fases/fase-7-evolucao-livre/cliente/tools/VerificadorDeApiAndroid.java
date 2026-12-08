import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Procura, nas classes compiladas do jogo, chamadas a APIs do Java que não
 * existem no Android mínimo do jogo (API 26) e que o D8 não converte.
 *
 * Como funciona:
 * <ol>
 *   <li>o javap lista os métodos e campos de java.* e javax.* que cada .class usa;</li>
 *   <li>o api-versions.xml do Android SDK diz em que API cada um apareceu no Android;</li>
 *   <li>o BackportedMethodList do D8 diz quais métodos novos ele converte ("backport")
 *       para funcionar em APIs antigas (por exemplo, List.of e String.isBlank);</li>
 *   <li>os records são uma construção da LINGUAGEM: o D8 reescreve cada record
 *       (a superclasse java.lang.Record vira uma classe interna dele, RecordTag), então
 *       a referência a java.lang.Record não chega ao aparelho;</li>
 *   <li>sobra o que é mais novo que a API mínima e não tem conversão: isso quebraria no aparelho.</li>
 * </ol>
 *
 * Rodar a partir de fases/fase-7-evolucao-livre/cliente, depois de compilar
 * (gradlew :android:assembleDebug):
 * <pre>
 *   java tools/VerificadorDeApiAndroid.java &lt;android-sdk&gt; [api-minima] [pastas de classes...]
 * </pre>
 * Sem pastas, verifica core/build/classes/java/main e as classes do launcher Android.
 * Termina com código 1 se encontrar algum problema.
 */
public class VerificadorDeApiAndroid {

    private static final Pattern REFERENCIA = Pattern.compile(
            "// (Method|InterfaceMethod|Field) (java[x]?/[\\w/$]+)\\.(\"?[\\w<>$]+\"?):(\\S+)");

    /** Um elemento (classe, método ou campo) do api-versions.xml. */
    private static final class ClasseDaApi {
        int desde = 1;
        final Map<String, Integer> membros = new HashMap<>();
        final List<String> supertipos = new ArrayList<>();
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("uso: java tools/VerificadorDeApiAndroid.java <android-sdk> [api-minima] [pastas...]");
            System.exit(2);
        }
        Path sdk = Paths.get(args[0]);
        int apiMinima = args.length > 1 ? Integer.parseInt(args[1]) : 26;
        List<Path> pastas = new ArrayList<>();
        for (int i = 2; i < args.length; i++) {
            pastas.add(Paths.get(args[i]));
        }
        if (pastas.isEmpty()) {
            pastas.add(Paths.get("core", "build", "classes", "java", "main"));
            pastas.add(Paths.get("android", "build", "intermediates", "javac", "debug", "compileDebugJavaWithJavac", "classes"));
        }

        Map<String, ClasseDaApi> api = lerApi(maisRecente(sdk.resolve("platforms"), "android-")
                .resolve("data").resolve("api-versions.xml"));
        Path d8 = maisRecente(sdk.resolve("build-tools"), "").resolve("lib").resolve("d8.jar");
        Set<String> backports = backports(d8, apiMinima);
        System.out.println("api-versions.xml: " + api.size() + " classes | backports do D8 (min-api " + apiMinima + "): "
                + backports.size());

        Set<String> referencias = new TreeSet<>();
        int arquivos = 0;
        for (Path pasta : pastas) {
            if (!Files.isDirectory(pasta)) {
                System.out.println("(pasta ausente, ignorada: " + pasta + ")");
                continue;
            }
            List<Path> classes;
            try (Stream<Path> todos = Files.walk(pasta)) {
                classes = todos.filter(p -> p.toString().endsWith(".class")).collect(Collectors.toList());
            }
            arquivos += classes.size();
            referencias.addAll(referenciasDe(classes));
        }

        List<String> problemas = new ArrayList<>();
        int convertidas = 0;
        for (String referencia : referencias) {
            String dono = referencia.substring(0, referencia.indexOf('#'));
            if (dono.equals("java/lang/Record")) {
                convertidas++;
                System.out.println("  reescrito pelo D8 (record): " + referencia);
                continue;
            }
            String membro = referencia.substring(referencia.indexOf('#') + 1);
            Integer desde = desde(api, dono, membro, new HashSet<>());
            if (desde == null || desde <= apiMinima) {
                continue;
            }
            if (backports.contains(referencia)) {
                convertidas++;
                System.out.println("  convertido pelo D8: " + referencia + " (API " + desde + ")");
            } else {
                problemas.add(referencia + " (API " + desde + ")");
            }
        }

        System.out.println(arquivos + " classes, " + referencias.size() + " referências a java.*/javax.*, "
                + convertidas + " convertidas pelo D8.");
        if (problemas.isEmpty()) {
            System.out.println("Nenhuma API acima da " + apiMinima + " sem conversão.");
            return;
        }
        System.out.println("APIs que NÃO existem na API " + apiMinima + ":");
        problemas.forEach(p -> System.out.println("  " + p));
        System.exit(1);
    }

    /** @return em que API o membro apareceu (procurando também nos supertipos), ou null se é desconhecido */
    private static Integer desde(Map<String, ClasseDaApi> api, String dono, String membro, Set<String> visitados) {
        ClasseDaApi classe = api.get(dono);
        if (classe == null || !visitados.add(dono)) {
            return null;
        }
        Integer proprio = classe.membros.get(membro);
        if (proprio != null) {
            return Math.max(proprio, classe.desde);
        }
        for (String supertipo : classe.supertipos) {
            Integer herdado = desde(api, supertipo, membro, visitados);
            if (herdado != null) {
                return herdado;
            }
        }
        return null;
    }

    private static Set<String> referenciasDe(List<Path> classes) throws IOException, InterruptedException {
        Set<String> referencias = new HashSet<>();
        // Em lotes, para a linha de comando não ficar longa demais (Windows).
        for (int inicio = 0; inicio < classes.size(); inicio += 50) {
            List<String> comando = new ArrayList<>();
            comando.add(Paths.get(System.getProperty("java.home"), "bin", "javap").toString());
            comando.add("-c");
            comando.add("-p");
            for (Path classe : classes.subList(inicio, Math.min(classes.size(), inicio + 50))) {
                comando.add(classe.toString());
            }
            for (String linha : executar(comando)) {
                Matcher m = REFERENCIA.matcher(linha);
                if (m.find()) {
                    String nome = m.group(3).replace("\"", "");
                    String membro = m.group(1).equals("Field") ? nome : nome + m.group(4);
                    referencias.add(m.group(2) + "#" + membro);
                }
            }
        }
        return referencias;
    }

    private static Set<String> backports(Path d8, int apiMinima) throws IOException, InterruptedException {
        List<String> comando = List.of(Paths.get(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", d8.toString(), "com.android.tools.r8.BackportedMethodList", "--min-api", Integer.toString(apiMinima));
        return new HashSet<>(executar(comando));
    }

    private static Map<String, ClasseDaApi> lerApi(Path arquivo) throws Exception {
        Document documento = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(arquivo.toFile());
        Map<String, ClasseDaApi> api = new HashMap<>();
        NodeList classes = documento.getElementsByTagName("class");
        for (int i = 0; i < classes.getLength(); i++) {
            Element elemento = (Element) classes.item(i);
            ClasseDaApi classe = new ClasseDaApi();
            classe.desde = since(elemento, 1);
            for (String tag : new String[] {"method", "field"}) {
                NodeList membros = elemento.getElementsByTagName(tag);
                for (int j = 0; j < membros.getLength(); j++) {
                    Element membro = (Element) membros.item(j);
                    classe.membros.put(membro.getAttribute("name"), since(membro, classe.desde));
                }
            }
            for (String tag : new String[] {"extends", "implements"}) {
                NodeList supertipos = elemento.getElementsByTagName(tag);
                for (int j = 0; j < supertipos.getLength(); j++) {
                    classe.supertipos.add(((Element) supertipos.item(j)).getAttribute("name"));
                }
            }
            api.put(elemento.getAttribute("name"), classe);
        }
        return api;
    }

    private static int since(Element elemento, int padrao) {
        String valor = elemento.getAttribute("since");
        return valor.isEmpty() ? padrao : Integer.parseInt(valor);
    }

    /** A subpasta de versão mais alta (por exemplo, platforms/android-35 ou build-tools/34.0.0). */
    private static Path maisRecente(Path pasta, String prefixo) throws IOException {
        try (Stream<Path> itens = Files.list(pasta)) {
            return itens.filter(p -> p.getFileName().toString().startsWith(prefixo))
                    .max((a, b) -> comparar(a.getFileName().toString().substring(prefixo.length()),
                            b.getFileName().toString().substring(prefixo.length())))
                    .orElseThrow(() -> new IOException("nada em " + pasta));
        }
    }

    private static int comparar(String a, String b) {
        String[] pa = a.split("\\D+");
        String[] pb = b.split("\\D+");
        for (int i = 0; i < Math.max(pa.length, pb.length); i++) {
            int x = i < pa.length && !pa[i].isEmpty() ? Integer.parseInt(pa[i]) : 0;
            int y = i < pb.length && !pb[i].isEmpty() ? Integer.parseInt(pb[i]) : 0;
            if (x != y) {
                return Integer.compare(x, y);
            }
        }
        return 0;
    }

    private static List<String> executar(List<String> comando) throws IOException, InterruptedException {
        Process processo = new ProcessBuilder(comando).redirectErrorStream(true).start();
        List<String> linhas = new ArrayList<>();
        try (BufferedReader leitor = new BufferedReader(
                new InputStreamReader(processo.getInputStream(), StandardCharsets.UTF_8))) {
            String linha;
            while ((linha = leitor.readLine()) != null) {
                linhas.add(linha.trim());
            }
        }
        if (processo.waitFor() != 0) {
            throw new IOException("falhou: " + String.join(" ", comando.subList(0, Math.min(3, comando.size()))));
        }
        return linhas;
    }
}
