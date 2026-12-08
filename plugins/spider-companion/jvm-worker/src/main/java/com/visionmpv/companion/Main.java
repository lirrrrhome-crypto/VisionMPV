package com.visionmpv.companion;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * NDJSON stdio RPC entrypoint for Vision Spider Companion's JVM worker.
 * Redirects System.out to System.err while keeping the original stdout strictly for JSON frames.
 */
public final class Main {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() {}.getType();

    public static void main(String[] args) throws Exception {
        PrintStream rpcOut = System.out;
        System.setOut(System.err);

        String dataDirArg = System.getProperty("vision.companion.dataDir", "");
        if (dataDirArg.isEmpty() && args.length > 0) {
            dataDirArg = args[0];
        }
        File dataDir = dataDirArg.isEmpty()
                ? new File(System.getProperty("java.io.tmpdir"), "vision-spider-jvm")
                : new File(dataDirArg);
        dataDir.mkdirs();

        try (SpiderHost host = new SpiderHost(dataDir);
             BufferedReader in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8))) {

            // Emit ready handshake
            emit(rpcOut, Map.of("event", "ready", "version", "1.0.0", "java", System.getProperty("java.version")));

            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                Object id = null;
                try {
                    Map<String, Object> req = GSON.fromJson(line, MAP_TYPE);
                    id = req.get("id");
                    String op = String.valueOf(req.getOrDefault("op", ""));
                    Object result = switch (op) {
                        case "ping" -> Map.of("pong", true);
                        case "inspectJar" -> {
                            File jar = new File(String.valueOf(req.get("jarPath")));
                            yield host.inspectJar(jar).toMap();
                        }
                        case "call" -> {
                            String siteKey = String.valueOf(req.getOrDefault("siteKey", ""));
                            String api = String.valueOf(req.getOrDefault("api", ""));
                            String ext = req.get("ext") == null ? "" : String.valueOf(req.get("ext"));
                            File jar = new File(String.valueOf(req.get("jarPath")));
                            String method = String.valueOf(req.getOrDefault("method", ""));
                            @SuppressWarnings("unchecked")
                            Map<String, Object> callArgs = req.get("args") instanceof Map<?, ?> m
                                    ? (Map<String, Object>) m : Map.of();
                            long timeoutMs = req.get("timeoutMs") instanceof Number n ? n.longValue() : 15000L;
                            yield host.invoke(siteKey, api, ext, jar, method, callArgs, timeoutMs);
                        }
                        case "shutdown" -> {
                            emitOk(rpcOut, id, Map.of("bye", true));
                            yield "__EXIT__";
                        }
                        default -> throw new IllegalArgumentException("Unknown op: " + op);
                    };
                    if ("__EXIT__".equals(result)) break;
                    emitOk(rpcOut, id, result);
                } catch (Throwable e) {
                    Map<String, Object> err = new LinkedHashMap<>();
                    err.put("id", id);
                    err.put("ok", false);
                    err.put("error", e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
                    emit(rpcOut, err);
                }
            }
        }
    }

    private static void emitOk(PrintStream out, Object id, Object result) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("id", id);
        resp.put("ok", true);
        resp.put("result", result);
        emit(out, resp);
    }

    private static synchronized void emit(PrintStream out, Map<String, Object> frame) {
        out.println(GSON.toJson(frame));
        out.flush();
    }
}
