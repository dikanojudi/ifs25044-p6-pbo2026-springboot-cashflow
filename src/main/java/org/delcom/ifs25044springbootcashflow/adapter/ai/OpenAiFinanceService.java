
package org.delcom.ifs25044springbootcashflow.adapter.ai;

import org.delcom.ifs25044springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25044springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25044springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25044springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25044springbootcashflow.domain.repository.IFinanceAiService;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Adapter HTTP ke API OpenAI-compatible (POST {endpoint}/chat/completions).
 * Mengubah teks bebas menjadi daftar {description, amount, type}.
 */
public class OpenAiFinanceService implements IFinanceAiService {

    static final String SYSTEM_PROMPT = """
            Kamu adalah asisten pencatat keuangan pribadi.
            Ubah teks pengguna menjadi daftar transaksi keuangan.
            Balas HANYA dengan array JSON tanpa penjelasan dan tanpa markdown, dengan format:
            [{"description":"keterangan singkat","amount":15000,"type":"EXPENSE"}]
            Aturan: amount adalah bilangan bulat positif dalam rupiah (tanpa titik/koma/simbol);
            type hanya boleh "INCOME" (pemasukan) atau "EXPENSE" (pengeluaran).
            Jika tidak ada transaksi di teks, balas [].
            """;

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient client;

    public OpenAiFinanceService(String endpoint, String apiKey, String model) {
        this.endpoint = endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
        this.apiKey = apiKey;
        this.model = model;
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException {
        if (apiKey == null || apiKey.isBlank() || model == null || model.isBlank()) {
            throw new DomainException("Konfigurasi AI belum lengkap. Isi OPENAI_KEY dan OPENAI_MODEL di .env");
        }
        HttpResponse<String> response;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(endpoint + "/chat/completions"))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(buildRequestBody(prompt)))
                    .build();
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException | IllegalArgumentException e) {
            throw new DomainException("Tidak dapat menghubungi layanan AI", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DomainException("Permintaan AI dibatalkan", e);
        }
        if (response.statusCode() / 100 != 2) {
            throw new DomainException("Layanan AI mengembalikan HTTP " + response.statusCode());
        }
        return parseResponse(response.body());
    }

    String buildRequestBody(String prompt) {
        return "{\"model\":" + MiniJson.quote(model)
                + ",\"temperature\":0.2"
                + ",\"messages\":["
                + "{\"role\":\"system\",\"content\":" + MiniJson.quote(SYSTEM_PROMPT) + "},"
                + "{\"role\":\"user\",\"content\":" + MiniJson.quote(prompt) + "}]}";
    }

    /** Mengambil choices[0].message.content lalu mengubahnya menjadi daftar transaksi. */
    @SuppressWarnings("unchecked")
    List<AiGeneratedTransaction> parseResponse(String body) throws DomainException {
        String content;
        try {
            Map<String, Object> root = (Map<String, Object>) MiniJson.parse(body);
            List<Object> choices = (List<Object>) root.get("choices");
            Map<String, Object> message = (Map<String, Object>) ((Map<String, Object>) choices.get(0)).get("message");
            content = (String) message.get("content");
        } catch (ClassCastException | NullPointerException | IndexOutOfBoundsException
                 | IllegalArgumentException e) {
            throw new DomainException("Format respons AI tidak dikenali", e);
        }
        return parseTransactions(content);
    }

    /** Toleran terhadap pembungkus markdown (```json ... ```) di sekitar array. */
    List<AiGeneratedTransaction> parseTransactions(String content) throws DomainException {
        int start = content == null ? -1 : content.indexOf('[');
        int end = content == null ? -1 : content.lastIndexOf(']');
        if (start < 0 || end < start) {
            throw new DomainException("AI tidak mengembalikan daftar transaksi");
        }
        Object parsed;
        try {
            parsed = MiniJson.parse(content.substring(start, end + 1));
        } catch (IllegalArgumentException e) {
            throw new DomainException("JSON dari AI tidak valid", e);
        }
        List<AiGeneratedTransaction> result = new ArrayList<>();
        for (Object item : (List<?>) parsed) {
            AiGeneratedTransaction tx = toTransaction(item);
            if (tx != null) {
                result.add(tx);
            }
        }
        if (result.isEmpty()) {
            throw new DomainException("AI tidak menghasilkan transaksi yang valid");
        }
        return result;
    }

    private static AiGeneratedTransaction toTransaction(Object item) {
        if (!(item instanceof Map<?, ?> map)) {
            return null;
        }
        if (!(map.get("description") instanceof String description) || description.isBlank()) {
            return null;
        }
        Long amount = toAmount(map.get("amount"));
        if (amount == null || amount <= 0) {
            return null;
        }
        try {
            return new AiGeneratedTransaction(description.trim(), amount,
                    TransactionType.parse(String.valueOf(map.get("type"))));
        } catch (ValidationException e) {
            return null;
        }
    }

    private static Long toAmount(Object value) {
        if (value instanceof BigDecimal number) {
            return number.setScale(0, RoundingMode.HALF_UP).longValue();
        }
        if (value instanceof String text) {
            try {
                return Long.parseLong(text.replaceAll("[^0-9]", ""));
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }
}
