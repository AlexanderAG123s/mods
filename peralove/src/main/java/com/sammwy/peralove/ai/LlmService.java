package com.sammwy.peralove.ai;

import com.sammwy.peralove.relationship.NpcProfile;
import com.sammwy.peralove.relationship.RelationshipTier;
import com.sammwy.peralove.social.PlayerSocialStats;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LlmService {

    private static final LlmService INSTANCE = new LlmService();

    public static LlmService get() {
        return INSTANCE;
    }

    private final ExecutorService executor = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "PeraLove-LlmWorker");
        t.setDaemon(true);
        return t;
    });

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    private final Random random = new Random();
    private static final Pattern AFFECTION_PATTERN = Pattern.compile("\\[([+-]?\\d+)\\]");

    public static class Response {
        public final String text;
        public final int affectionDelta;

        public Response(String text, int affectionDelta) {
            this.text = text;
            this.affectionDelta = affectionDelta;
        }
    }

    public CompletableFuture<Response> chat(NpcProfile npc, String playerMessage, String playerName) {
        return chat(npc, playerMessage, playerName, null);
    }

    public CompletableFuture<Response> chat(NpcProfile npc, String playerMessage, String playerName, PlayerSocialStats stats) {
        LlmConfig config = LlmConfig.get();

        if (config.provider == LlmProvider.OFFLINE || !config.hasApiKey()) {
            return CompletableFuture.supplyAsync(() -> generateOfflineResponse(npc, playerMessage), executor);
        }

        return CompletableFuture.supplyAsync(() -> {
            try {
                String systemPrompt = PromptBuilder.buildSystemPrompt(npc, playerName, stats);
                String rawText = "";

                if (config.provider == LlmProvider.GEMINI) {
                    rawText = callGemini(config, systemPrompt, playerMessage);
                } else if (config.provider == LlmProvider.OPENAI) {
                    rawText = callOpenAi(config, systemPrompt, playerMessage);
                } else if (config.provider == LlmProvider.OLLAMA_LOCAL) {
                    rawText = callOllama(config, systemPrompt, playerMessage);
                }

                if (rawText != null && !rawText.isBlank()) {
                    return parseResponse(rawText);
                }
            } catch (Throwable t) {
                // Silently fallback to offline rule-based response on error/timeout
            }
            return generateOfflineResponse(npc, playerMessage);
        }, executor);
    }

    private String callGemini(LlmConfig config, String systemPrompt, String userMessage) throws Exception {
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + config.model + ":generateContent?key=" + config.apiKey;
        String combined = escapeJson(systemPrompt + "\n\nMensaje del jugador: \"" + userMessage + "\"");
        String payload = "{\"contents\":[{\"parts\":[{\"text\":\"" + combined + "\"}]}],\"generationConfig\":{\"temperature\":" + config.temperature + ",\"maxOutputTokens\":" + config.maxTokens + "}}";

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(6))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() == 200) {
            // Extract text from Gemini JSON {"candidates":[{"content":{"parts":[{"text":"..."}]}}]}
            String body = res.body();
            int pIdx = body.indexOf("\"text\": \"");
            if (pIdx != -1) {
                int endIdx = body.indexOf("\"", pIdx + 9);
                if (endIdx != -1) {
                    return unescapeJson(body.substring(pIdx + 9, endIdx));
                }
            }
        }
        return null;
    }

    private String callOpenAi(LlmConfig config, String systemPrompt, String userMessage) throws Exception {
        String url = (config.customEndpoint != null && !config.customEndpoint.isBlank()) ? config.customEndpoint : "https://api.openai.com/v1/chat/completions";
        String sysEsc = escapeJson(systemPrompt);
        String usrEsc = escapeJson(userMessage);
        String payload = "{\"model\":\"" + config.model + "\",\"messages\":[{\"role\":\"system\",\"content\":\"" + sysEsc + "\"},{\"role\":\"user\",\"content\":\"" + usrEsc + "\"}],\"max_tokens\":" + config.maxTokens + ",\"temperature\":" + config.temperature + "}";

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(6))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + config.apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() == 200) {
            String body = res.body();
            int cIdx = body.indexOf("\"content\": \"");
            if (cIdx != -1) {
                int endIdx = body.indexOf("\"", cIdx + 12);
                if (endIdx != -1) {
                    return unescapeJson(body.substring(cIdx + 12, endIdx));
                }
            }
        }
        return null;
    }

    private String callOllama(LlmConfig config, String systemPrompt, String userMessage) throws Exception {
        String url = (config.customEndpoint != null && !config.customEndpoint.isBlank()) ? config.customEndpoint : "http://localhost:11434/api/generate";
        String combined = escapeJson(systemPrompt + "\n\nMensaje: " + userMessage);
        String payload = "{\"model\":\"" + config.model + "\",\"prompt\":\"" + combined + "\",\"stream\":false}";

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();

        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() == 200) {
            String body = res.body();
            int rIdx = body.indexOf("\"response\": \"");
            if (rIdx != -1) {
                int endIdx = body.indexOf("\"", rIdx + 13);
                if (endIdx != -1) {
                    return unescapeJson(body.substring(rIdx + 13, endIdx));
                }
            }
        }
        return null;
    }

    private Response parseResponse(String raw) {
        int delta = 0;
        Matcher m = AFFECTION_PATTERN.matcher(raw);
        if (m.find()) {
            try {
                delta = Integer.parseInt(m.group(1));
            } catch (Exception ignored) {}
            raw = raw.replace(m.group(0), "").trim();
        }
        return new Response(raw, delta);
    }

    public Response generateOfflineResponse(NpcProfile npc, String msg) {
        String lower = msg.toLowerCase();
        int delta = 1;
        String reply;

        RelationshipTier tier = npc.getTier();

        if (npc.dereType != null && npc.dereType != com.sammwy.peralove.relationship.DereType.NONE) {
            return generateDereOfflineResponse(npc, lower, tier);
        }

        if (lower.contains("hola") || lower.contains("buenas") || lower.contains("hey")) {
            if (tier.minAffection >= 80) {
                reply = "¡Hola mi amor! 🥰 Estaba pensando en ti justo ahora.";
                delta = 2;
            } else if (tier.minAffection >= 40) {
                reply = "¡Hola! Qué gusto saber de ti por PeraMatch. ¿Qué tal tu día?";
                delta = 1;
            } else {
                reply = "Hola, me alegra que me hayas escrito por aquí.";
                delta = 1;
            }
        } else if (lower.contains("flor") || lower.contains("regalo") || lower.contains("chocolate") || lower.contains("para ti")) {
            reply = "¡Oh, qué detalle tan dulce! Me encantan estos gestos. Muchas gracias 💕";
            delta = 3;
        } else if (lower.contains("te amo") || lower.contains("te quiero") || lower.contains("amor")) {
            if (tier.minAffection >= 80) {
                reply = "Yo también te amo muchísimo. No imagino mi vida sin ti en este mundo.";
                delta = 3;
            } else if (tier.minAffection >= 40) {
                reply = "¡Vaya, me sonrojas! Vamos poco a poco, pero me gustas mucho. 😊";
                delta = 2;
            } else {
                reply = "¿Tan pronto? Haha, eres muy directo/a, ¡pero me agradas!";
                delta = 1;
            }
        } else if (lower.contains("salir") || lower.contains("cita") || lower.contains("vamos") || lower.contains("cine")) {
            reply = "¡Me parece un gran plan! Avísame cuándo pasas por " + npc.locationName + " y salimos.";
            delta = 2;
        } else {
            // Trait-based response
            switch (npc.trait) {
                case ADVENTUROUS -> reply = "¡Totalmente! Siempre listo/a para explorar cosas nuevas. ¿Cuándo vamos de expedición?";
                case ROMANTIC -> reply = "Siempre me gusta hablar contigo, haces que el tiempo en la aldea vuele. ✨";
                case SHY -> reply = "A veces me cuesta responder rápido... pero me alegra mucho cuando me escribes.";
                case WITTY -> reply = "Haha, tienes un estilo único. Por eso me alegra haber hecho match contigo.";
                case SARCASM -> reply = "¿En serio? No me digas... bueno, está bien, te lo concedo esta vez. 😜";
                default -> reply = "Me parece genial. Me gusta mucho conversar contigo por la app.";
            }
        }

        return new Response(reply, delta);
    }

    private Response generateDereOfflineResponse(NpcProfile npc, String lower, RelationshipTier tier) {
        int delta = 1;
        String reply;
        boolean highTier = tier.minAffection >= 60;
        boolean midTier = tier.minAffection >= 30;

        switch (npc.dereType) {
            case TSUNDERE -> {
                if (lower.contains("hola") || lower.contains("hey")) {
                    if (highTier) {
                        reply = "B-Baka... ¡te tardaste mucho en responder! No es que me preocupara ni nada... pero me alegra verte. 💕";
                        delta = 2;
                    } else {
                        reply = "¡Hmph! ¿Por qué me escribes tan de repente? No es que estuviera esperando tu notificación...";
                        delta = 1;
                    }
                } else if (lower.contains("flor") || lower.contains("regalo") || lower.contains("chocolate") || lower.contains("para ti")) {
                    reply = "¿Q-qué es esto? ¿Un regalo para mí? B-bueno, supongo que lo aceptaré... pero no te hagas ilusiones. ¡G-gracias!";
                    delta = 3;
                } else if (lower.contains("te amo") || lower.contains("te quiero") || lower.contains("linda") || lower.contains("hermosa")) {
                    if (highTier) {
                        reply = "¡Idiota! ¡No digas esas cosas tan repentinas que me haces sonrojar toda la cara! ...Yo también te quiero, b-baka.";
                        delta = 3;
                    } else {
                        reply = "¿E-eh?! ¡¿Qué estás diciendo?! ¡Baka, baka, baka! ¡Apenas nos estamos conociendo!";
                        delta = 0;
                    }
                } else if (lower.contains("cita") || lower.contains("salir") || lower.contains("vamos")) {
                    reply = "B-bueno, si insistes tanto supongo que puedo hacer un espacio en mi agenda... ¡pero tú pagas las esmeraldas!";
                    delta = 2;
                } else {
                    reply = highTier ? "¡Cállate y sigue hablándome! Me gusta cuando me escribes, aunque seas un baka." : "¡No me malinterpretes! Solo respondo porque sería de mala educación dejarte en visto.";
                }
            }
            case YANDERE -> {
                if (lower.contains("hola") || lower.contains("hey")) {
                    reply = "¡Por fin me escribes! He estado mirando el teléfono cada segundo esperando tu mensaje... nadie más te estaba distrayendo, ¿verdad? ❤️";
                    delta = 2;
                } else if (lower.contains("flor") || lower.contains("regalo") || lower.contains("chocolate")) {
                    reply = "¡Un regalo solo para mí! Lo guardaré en un altar especial para siempre... somos el uno para el otro, ¿lo sabes, verdad?";
                    delta = 4;
                } else if (lower.contains("te amo") || lower.contains("te quiero") || lower.contains("amor")) {
                    reply = "Lo sabía... ¡lo sabía! Pienso en ti día y noche. Si alguien intentara separarnos, me aseguraría de que desaparezca de este mundo. Eres MÍO.";
                    delta = 4;
                } else if (lower.contains("cita") || lower.contains("salir")) {
                    reply = "¡Sí, sí, mil veces sí! Solo tú y yo, donde nadie pueda vernos ni interrumpirnos jamás... ❤️";
                    delta = 3;
                } else {
                    reply = "Nunca te alejes de mí, ¿prometido? Siempre estaré cuidándote desde las sombras, mi amor.";
                    delta = 2;
                }
            }
            case KUUDERE -> {
                if (lower.contains("hola") || lower.contains("hey")) {
                    reply = highTier ? "Hola. La presencia de tu mensaje ha estabilizado mis constantes emocionales en un estado óptimo." : "Hola. Registrando tu mensaje en mi terminal.";
                    delta = 1;
                } else if (lower.contains("flor") || lower.contains("regalo") || lower.contains("chocolate")) {
                    reply = "El análisis estructural revela una alta calidad en este presente. Lo preservaré meticulosamente. Gracias.";
                    delta = 3;
                } else if (lower.contains("te amo") || lower.contains("te quiero")) {
                    if (highTier) {
                        reply = "Esa afirmación produce fluctuaciones no controladas en mis neurotransmisores. Conclusión: yo también experimento esa afección hacia ti.";
                        delta = 3;
                    } else {
                        reply = "Una declaración prematura según mis modelos probabilísticos. Sin embargo, no resulta desagradable.";
                        delta = 1;
                    }
                } else {
                    reply = highTier ? "...Me agrada el silencio que compartimos, pero conversar contigo es aún más eficiente." : "Mensaje procesado. Prosigue, te escucho con atención.";
                }
            }
            case DANDERE -> {
                if (lower.contains("hola") || lower.contains("hey")) {
                    reply = "H-hola... e-eto... me alegra tanto que me hayas escrito... tenía miedo de molestarte si te enviaba mensaje yo primero...";
                    delta = 1;
                } else if (lower.contains("flor") || lower.contains("regalo") || lower.contains("chocolate")) {
                    reply = "¡A-ah! ¡¿Es para mí?! E-es demasiado hermoso... m-muchísimas gracias, lo cuidaré con todo mi corazón... 🌸";
                    delta = 3;
                } else if (lower.contains("te amo") || lower.contains("te quiero")) {
                    reply = highTier ? "¡D-dios mío! *se tapa la cara sonrojada* Y-yo... yo también siento lo mismo por ti... gracias por ser tan dulce conmigo..." : "¡E-eh! *se sonroja completamente* U-um... n-no sé qué decir... m-me haces muy feliz...";
                    delta = 3;
                } else {
                    reply = "N-no soy muy buena hablando... pero me esfuerzo mucho cuando es contigo. G-gracias por estar aquí.";
                }
            }
            case DEREDERE -> {
                if (lower.contains("hola") || lower.contains("hey")) {
                    reply = "¡Yaaay! ¡Hola, hola! ¡Estaba saltando de emoción al ver tu nombre en PeraMatch! ¿Qué hacemos hoy? ✨";
                    delta = 2;
                } else if (lower.contains("flor") || lower.contains("regalo") || lower.contains("chocolate")) {
                    reply = "¡Waaa, es el mejor regalo del mundo entero! ¡Te daría un abrazo gigante ahora mismo si pudiera atravesar la pantalla! 🥰";
                    delta = 4;
                } else if (lower.contains("te amo") || lower.contains("te quiero")) {
                    reply = "¡Y yo a ti, con todo mi corazón y mil diamantes más! ¡Eres lo máximo del universo!";
                    delta = 3;
                } else {
                    reply = "¡Contigo todos los días se sienten como un día soleado en los prados de girasoles! 🌻";
                }
            }
            case HIMEDERE -> {
                if (lower.contains("hola") || lower.contains("hey")) {
                    reply = "¿Por fin te dignas a presentarte ante mí? Ohohoho~ Más te vale haber traído algo digno de mi tiempo.";
                    delta = 1;
                } else if (lower.contains("flor") || lower.contains("regalo") || lower.contains("chocolate")) {
                    reply = "Vaya, al menos tienes buen gusto. Una ofrenda digna de mi presencia. Me complace tu devoción, plebeyo favorito. 👑";
                    delta = 3;
                } else if (lower.contains("te amo") || lower.contains("te quiero")) {
                    reply = highTier ? "Ohoho~ Es natural que caigas rendido a mis encantos. Aunque... debo admitir que tu lealtad ha conquistado mi corazón." : "¿Esperas que me impresione tan fácilmente? Ohohoho, ¡deberás esforzarte mucho más por esta princesa!";
                    delta = 2;
                } else {
                    reply = "Asegúrate de que tus modales sean impecables. Aunque me agradas bastante cuando me prestas toda tu atención.";
                }
            }
            case BAKADERE -> {
                if (lower.contains("hola") || lower.contains("hey")) {
                    reply = "¡Holis! Casi tiro el teléfono a la lava por contestar rápido, ¡pero aquí estoy sana y salva! ¡Yipi!";
                    delta = 1;
                } else if (lower.contains("flor") || lower.contains("regalo") || lower.contains("chocolate")) {
                    reply = "¡Oohhh! ¡Una cosita brillante! ¡Amo, amo, amo! ¡Me lo voy a poner en el sombrero de inmediato! 🐾";
                    delta = 3;
                } else if (lower.contains("te amo") || lower.contains("te quiero")) {
                    reply = "¡Awww! ¡Yo también te quiero un montón montonoso! ¡Eres más genial que una espada de diamantes!";
                    delta = 3;
                } else {
                    reply = "¡Jeje! Me distraje persiguiendo un pollo, pero ya volví. ¿De qué hablábamos?";
                }
            }
            case MAYADERE -> {
                if (lower.contains("hola") || lower.contains("hey")) {
                    reply = "¿Buscando problemas o solo buscando mi compañía? Ten cuidado, morder no está fuera de mis opciones... pero me caes bien.";
                    delta = 1;
                } else if (lower.contains("flor") || lower.contains("regalo") || lower.contains("chocolate")) {
                    reply = "¿Un soborno? Je... es un soborno muy tentador. Me quedo con el regalo y contigo. Buen trato.";
                    delta = 3;
                } else if (lower.contains("te amo") || lower.contains("te quiero")) {
                    reply = highTier ? "Al principio planeaba robarte todo en la noche... pero supongo que tú eres mi único tesoro ahora. No me decepciones." : "¿Una declaración tan osada a alguien como yo? Tienes agallas, me gusta eso en un objetivo.";
                    delta = 3;
                } else {
                    reply = "Mantén la guardia alta ahí afuera... o mejor aún, quédate cerca de mí y yo te cuidaré las espaldas.";
                }
            }
            default -> {
                reply = "Me alegra hablar contigo. Cuéntame más.";
            }
        }

        return new Response(reply, delta);
    }

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static String unescapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }
}

