package org.delcom.ifs25044springbootcashflow.adapter.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.delcom.ifs25044springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25044springbootcashflow.domain.exception.DomainException;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Memakai HttpServer lokal milik JDK: tidak memanggil server AI sungguhan. */
class OpenAiFinanceServiceTest {

    private HttpServer server;
    private final AtomicReference<String> lastPath = new AtomicReference<>();
    private final AtomicReference<String> lastAuth = new AtomicReference<>();
    private final AtomicReference<String> lastBody = new AtomicReference<>();
    private volatile long delayMillis = 0;

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private String start(int status, String responseBody) throws Exception {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            lastPath.set(exchange.getRequestURI().getPath());
            lastAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            if (delayMillis > 0) {
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException ignored) {
                    // abaikan
                }
            }
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        return "http://localhost:" + server.getAddress().getPort() + "/v1";
    }

    /** Membungkus teks "content" ke format respons chat completions. */
    private static String completion(String content) {
        return "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":" + MiniJson.quote(content) + "}}]}";
    }

    @Test
    void successfulCallParsesFencedJsonAndSkipsInvalidItems() throws Exception {
        String content = "Berikut hasilnya:\n```json\n[\n"
                + " {\"description\":\"  Gaji  \",\"amount\":5000000,\"type\":\"INCOME\"},\n"
                + " {\"description\":\"Makan\",\"amount\":\"Rp 25.000\",\"type\":\"expense\"},\n"
                + " {\"description\":\"Kopi\",\"amount\":1500.5,\"type\":\"Pengeluaran\"},\n"
                + " 42,\n"
                + " {\"amount\":1,\"type\":\"INCOME\"},\n"
                + " {\"description\":\" \",\"amount\":1,\"type\":\"INCOME\"},\n"
                + " {\"description\":123,\"amount\":1,\"type\":\"INCOME\"},\n"
                + " {\"description\":\"tanpa jumlah\",\"type\":\"INCOME\"},\n"
                + " {\"description\":\"jumlah teks salah\",\"amount\":\"abc\",\"type\":\"INCOME\"},\n"
                + " {\"description\":\"jumlah boolean\",\"amount\":true,\"type\":\"INCOME\"},\n"
                + " {\"description\":\"nol\",\"amount\":0,\"type\":\"INCOME\"},\n"
                + " {\"description\":\"negatif\",\"amount\":-5,\"type\":\"INCOME\"},\n"
                + " {\"description\":\"tipe salah\",\"amount\":5,\"type\":\"transfer\"}\n"
                + "]\n```";
        String endpoint = start(200, completion(content)) + "/"; // slash di akhir ikut dibuang

        OpenAiFinanceService service = new OpenAiFinanceService(endpoint, "kunci-rahasia", "model-x");
        List<AiGeneratedTransaction> result = service.generateTransactions("gaji 5 juta, makan 25 ribu");

        assertThat(result).containsExactly(
                new AiGeneratedTransaction("Gaji", 5_000_000, TransactionType.INCOME),
                new AiGeneratedTransaction("Makan", 25_000, TransactionType.EXPENSE),
                new AiGeneratedTransaction("Kopi", 1_501, TransactionType.EXPENSE));
        assertThat(lastPath.get()).isEqualTo("/v1/chat/completions");
        assertThat(lastAuth.get()).isEqualTo("Bearer kunci-rahasia");
        assertThat(lastBody.get()).contains("\"model\":\"model-x\"").contains("gaji 5 juta, makan 25 ribu");
    }

    @Test
    void failsWhenConfigurationIncomplete() {
        for (String[] cfg : new String[][]{{null, "m"}, {" ", "m"}, {"k", null}, {"k", " "}}) {
            OpenAiFinanceService s = new OpenAiFinanceService("http://localhost:1", cfg[0], cfg[1]);
            assertThatThrownBy(() -> s.generateTransactions("x"))
                    .isInstanceOf(DomainException.class).hasMessageContaining("OPENAI_KEY");
        }
    }

    @Test
    void failsOnHttpError() throws Exception {
        String endpoint = start(500, "{}");
        assertThatThrownBy(() -> new OpenAiFinanceService(endpoint, "k", "m").generateTransactions("x"))
                .isInstanceOf(DomainException.class).hasMessageContaining("HTTP 500");
    }

    @Test
    void failsWhenServerUnreachable() throws Exception {
        String endpoint = start(200, "{}");
        server.stop(0);
        assertThatThrownBy(() -> new OpenAiFinanceService(endpoint, "k", "m").generateTransactions("x"))
                .isInstanceOf(DomainException.class).hasMessageContaining("menghubungi");
    }

    @Test
    void failsOnInvalidEndpoint() {
        assertThatThrownBy(() -> new OpenAiFinanceService("bukan url", "k", "m").generateTransactions("x"))
                .isInstanceOf(DomainException.class).hasMessageContaining("menghubungi");
    }

    @Test
    void failsWhenThreadInterrupted() throws Exception {
        delayMillis = 500; // pastikan respons belum selesai saat thread di-interrupt
        String endpoint = start(200, completion("[]"));
        OpenAiFinanceService service = new OpenAiFinanceService(endpoint, "k", "m");
        Thread.currentThread().interrupt();
        try {
            assertThatThrownBy(() -> service.generateTransactions("x"))
                    .isInstanceOf(DomainException.class).hasMessageContaining("dibatalkan");
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        } finally {
            Thread.interrupted(); // bersihkan flag agar test lain tidak terpengaruh
        }
    }

    @Test
    void rejectsUnexpectedResponseShapes() {
        OpenAiFinanceService s = new OpenAiFinanceService("http://localhost:1", "k", "m");
        String[] bodies = {
                "bukan json", "[]", "{}", "{\"choices\":[]}", "{\"choices\":[{}]}",
                "{\"choices\":[{\"message\":{\"content\":5}}]}"
        };
        for (String body : bodies) {
            assertThatThrownBy(() -> s.parseResponse(body))
                    .as(body).isInstanceOf(DomainException.class).hasMessageContaining("tidak dikenali");
        }
    }

    @Test
    void rejectsBadContent() {
        OpenAiFinanceService s = new OpenAiFinanceService("http://localhost:1", "k", "m");
        assertThatThrownBy(() -> s.parseTransactions(null)).hasMessageContaining("daftar transaksi");
        assertThatThrownBy(() -> s.parseTransactions("tidak ada array")).hasMessageContaining("daftar transaksi");
        assertThatThrownBy(() -> s.parseTransactions("] terbalik [")).hasMessageContaining("daftar transaksi");
        assertThatThrownBy(() -> s.parseTransactions("[1,]")).hasMessageContaining("tidak valid");
        assertThatThrownBy(() -> s.parseTransactions("[]")).hasMessageContaining("tidak menghasilkan");
        assertThatThrownBy(() -> s.parseTransactions("[{\"description\":\"x\",\"amount\":0,\"type\":\"INCOME\"}]"))
                .hasMessageContaining("tidak menghasilkan");
    }

    @Test
    void stubServiceReturnsFixedData() {
        assertThat(new InMemoryFinanceAiService().generateTransactions("apa saja")).hasSize(2);
        List<AiGeneratedTransaction> custom =
                List.of(new AiGeneratedTransaction("A", 1, TransactionType.INCOME));
        assertThat(new InMemoryFinanceAiService(custom).generateTransactions("x")).isSameAs(custom);
    }
}
