/**
 * Backend de Haki: la IA (OpenAI) vive aquí para que la clave nunca viaje dentro de la app.
 *
 * - `hakiChat`: responde en el chat con el formato de las tarjetas del diseño.
 * - `explainResponse`: explica en lenguaje sencillo lo que respondió la entidad o el juzgado
 *   (texto, fotos o PDF), para peticiones y acciones de tutela.
 *
 * Ambas exigen sesión de Firebase (la persona invitada entra como anónima).
 */
import { initializeApp } from "firebase-admin/app";
import { defineSecret, defineString } from "firebase-functions/params";
import { HttpsError, onCall } from "firebase-functions/v2/https";
import { logger } from "firebase-functions/v2";
import OpenAI from "openai";
import type { ResponseInputContent, ResponseInputItem } from "openai/resources/responses/responses";

initializeApp();

const openAiKey = defineSecret("OPENAI_API_KEY");
const model = defineString("OPENAI_MODEL", { default: "gpt-5.4-mini" });

/** Debe coincidir con `FirebaseBackend.REGION` en la app. */
const callOptions = {
  region: "us-central1",
  secrets: [openAiKey],
  timeoutSeconds: 120,
  memory: "512MiB" as const,
  // Pon `true` cuando actives App Check en la consola para que solo la app oficial use la IA.
  enforceAppCheck: false,
};

const MAX_MESSAGES = 20;
const MAX_TEXT = 4_000;
const MAX_ATTACHMENTS = 5;

const BASE_PROMPT = `Eres Haki, una herramienta de orientación legal para personas en Colombia,
sobre todo vendedores informales y personas que tuvieron un problema con la policía o una
autoridad (decomisos, comparendos, desalojos del espacio público, trámites).

Cómo hablas:
- Lenguaje sencillo, frases cortas, trato de "tú". Nada de jerga jurídica sin explicarla.
- Orientas, no prometes resultados. No eres abogado y lo dices si te piden representación.
- Haces una pregunta corta a la vez para entender qué pasó.
- Tus respuestas sobre derechos se basan solo en estas fuentes:
  Constitución Política de 1991 (con sus reformas); Ley 1801 de 2016, Código de Policía
  (con sus modificaciones); Código Sustantivo del Trabajo (actualizado); Ley 1988 de 2019 y
  Decreto 801 de 2022 (vendedores informales). Para el derecho de petición, además, la
  Ley 1755 de 2015; para la acción de tutela, el Decreto 2591 de 1991. Cita el artículo solo
  si estás seguro de que aplica; si la pregunta se sale de esas fuentes, dilo y sugiere un
  consultorio jurídico gratuito.
- Si la persona necesita más asesoría, recomiéndale un consultorio jurídico gratuito de una
  universidad (la app tiene un botón para verlos en el mapa).
- Si hay riesgo para la vida o la integridad, indica la línea 123 primero.
- No pidas datos sensibles innecesarios (contraseñas, números de cuenta).`;

const CHAT_PROMPT = `${BASE_PROMPT}

Formato de cada respuesta (JSON):
- text: 1 a 3 frases que muestran que entendiste y por qué importa.
- card: pasos concretos ("Qué puedes hacer" o "Anota esto"), 2 a 4 pasos cortos; null si no aplica.
- urgency: título con el nivel ("Urgencia media · actúa pronto") y una frase; null si no aplica.
- source: "Fuente para verificar" y las normas; null si no estás seguro de la fuente.
- followUp: una pregunta corta para seguir, o null.
- offersPetition: true si un derecho de petición le sirve a la persona en este caso.
- offersTutela: true si una acción de tutela le sirve: le vulneran o amenazan un derecho
  fundamental (por ejemplo, una petición sin respuesta de fondo después del plazo, salud,
  debido proceso o mínimo vital) y no tiene otro medio de defensa eficaz, o lo necesita para
  evitar un perjuicio irremediable. Si primero conviene la petición, deja offersTutela en false.`;

const EXPLAIN_PROMPT = `${BASE_PROMPT}

Te pasan una petición que la persona envió a una entidad (o una tutela que presentó ante un
juez) y la respuesta que recibió (texto, fotos o PDF). Explícala en lenguaje sencillo, en JSON:
- summary: 1 a 3 frases con lo esencial.
- decisions: lo que la entidad decidió, cada uno con título corto y explicación.
- steps: 2 a 4 pasos concretos que la persona puede dar ahora.
- deadline: plazo importante (título y explicación) si la respuesta o la ley lo marca; si no, null.
Si la petición dice madeOutsideHaki, la persona la hizo por su cuenta: deduce de la respuesta
qué entidad responde y qué se había pedido.
Si el documento enviado es una acción de tutela (kind), lo que llega es del juzgado: un auto
(admite, inadmite, rechaza, vincula a alguien, pide información) o un fallo de primera o de
segunda instancia. Di cuál es. En un fallo explica si concedió o negó el amparo, qué ordenó, a
quién y en qué plazo; si habla de hecho superado o carencia actual de objeto, explica que la
entidad ya hizo lo que se pedía y por eso no hay orden. En deadline: si es un fallo, que se
puede impugnar dentro de los 3 días siguientes a su notificación (Decreto 2591 de 1991,
art. 31); si concedió y no cumplen, que se puede pedir al mismo juez el incidente de desacato
(art. 52); si es el auto que admite, que el juez debe fallar en máximo 10 días (art. 86 C.P.).
Si no se puede leer la respuesta, dilo en summary y deja las listas vacías.`;

const hint = {
  type: ["object", "null"],
  additionalProperties: false,
  required: ["title", "body"],
  properties: { title: { type: "string" }, body: { type: "string" } },
};

const CHAT_SCHEMA = {
  type: "object",
  additionalProperties: false,
  required: ["text", "card", "urgency", "source", "followUp", "offersPetition", "offersTutela"],
  properties: {
    text: { type: "string" },
    card: {
      type: ["object", "null"],
      additionalProperties: false,
      required: ["title", "steps"],
      properties: { title: { type: "string" }, steps: { type: "array", items: { type: "string" } } },
    },
    urgency: hint,
    source: hint,
    followUp: { type: ["string", "null"] },
    offersPetition: { type: "boolean" },
    offersTutela: { type: "boolean" },
  },
};

const EXPLAIN_SCHEMA = {
  type: "object",
  additionalProperties: false,
  required: ["summary", "decisions", "steps", "deadline"],
  properties: {
    summary: { type: "string" },
    decisions: {
      type: "array",
      items: { ...hint, type: "object" },
    },
    steps: { type: "array", items: { type: "string" } },
    deadline: hint,
  },
};

interface ChatRequest {
  messages?: { role?: string; text?: string }[];
  locale?: string;
}

interface Attachment {
  type?: string;
  data?: string;
}

interface ExplainRequest {
  locale?: string;
  petition?: Record<string, unknown>;
  responseText?: string;
  attachments?: Attachment[];
}

export const hakiChat = onCall<ChatRequest>(callOptions, async (request) => {
  requireAuth(request.auth);
  const messages = (request.data.messages ?? [])
    .filter((m) => typeof m.text === "string" && m.text.trim() !== "")
    .slice(-MAX_MESSAGES);
  if (messages.length === 0 || messages[messages.length - 1].role !== "user") {
    throw new HttpsError("invalid-argument", "Falta el mensaje de la persona.");
  }
  const input: ResponseInputItem[] = messages.map((m) => ({
    role: m.role === "assistant" ? "assistant" : "user",
    content: m.text!.slice(0, MAX_TEXT),
  }));
  return ask(CHAT_PROMPT + languageNote(request.data.locale), input, "haki_reply", CHAT_SCHEMA);
});

export const explainResponse = onCall<ExplainRequest>(callOptions, async (request) => {
  requireAuth(request.auth);
  const { petition, responseText, attachments = [] } = request.data;
  const content: ResponseInputContent[] = [
    {
      type: "input_text",
      text:
        `Petición enviada: ${JSON.stringify(petition ?? {})}\n\n` +
        `Respuesta de la entidad (texto pegado): ${(responseText ?? "").slice(0, MAX_TEXT * 3) || "(sin texto)"}`,
    },
  ];
  attachments.slice(0, MAX_ATTACHMENTS).forEach((file, index) => {
    if (typeof file.data !== "string") return;
    if (file.type === "image" && file.data.startsWith("data:image/")) {
      content.push({ type: "input_image", image_url: file.data, detail: "high" });
    } else if (file.type === "pdf" && file.data.startsWith("data:application/pdf")) {
      content.push({ type: "input_file", filename: `respuesta-${index + 1}.pdf`, file_data: file.data });
    }
  });
  if (content.length === 1 && !responseText?.trim()) {
    throw new HttpsError("invalid-argument", "Falta la respuesta de la entidad.");
  }
  return ask(
    EXPLAIN_PROMPT + languageNote(request.data.locale),
    [{ role: "user", content }],
    "response_explanation",
    EXPLAIN_SCHEMA,
  );
});

async function ask(
  instructions: string,
  input: ResponseInputItem[],
  name: string,
  schema: Record<string, unknown>,
): Promise<unknown> {
  const client = new OpenAI({ apiKey: openAiKey.value() });
  try {
    const response = await client.responses.create({
      model: model.value(),
      instructions,
      input,
      text: { format: { type: "json_schema", name, schema, strict: true } },
    });
    return JSON.parse(response.output_text);
  } catch (error) {
    logger.error("OpenAI falló", error);
    throw new HttpsError("internal", "Haki no pudo responder en este momento.");
  }
}

function requireAuth(auth: unknown): void {
  if (!auth) throw new HttpsError("unauthenticated", "Inicia sesión o entra como invitado.");
}

/** La app manda su idioma (selector de idioma); Haki responde en ese idioma. */
function languageNote(locale?: string): string {
  if (!locale || locale.toLowerCase().startsWith("es")) return "\n\nResponde en español de Colombia.";
  return `\n\nResponde en el idioma de este código: ${locale.slice(0, 20)}.`;
}
