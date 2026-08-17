# Bài 4 — API Stream WebFlux với Dynamic ChatOptions

## API

`GET /api/v1/incident/stream`

Request parameters:

- `rawMessage`: tin nhắn sự cố.
- `temp`: temperature, mặc định `0.5`.
- `maxTokens`: giới hạn output, mặc định `1000`.

Controller trả `Flux<String>` với `Content-Type: text/event-stream`.

Mỗi chunk được đóng khung SSE:

```text
data: <chunk>

```

Header `X-Accel-Buffering: no` được thiết lập để Nginx không buffer response.

## Dynamic ChatOptions

Mỗi request tạo `OpenAiChatOptions` riêng:

```java
OpenAiChatOptions options = OpenAiChatOptions.builder()
        .temperature(temp)
        .maxTokens(maxTokens)
        .build();
```

Sau đó options được gắn vào `Prompt`, vì vậy request có thể sử dụng temperature/maxTokens khác nhau mà không sửa cấu hình global.

## WebFlux vs Web MVC

Web MVC thường sử dụng mô hình thread-per-request. Với request LLM kéo dài, worker thread có thể bị giữ trong thời gian chờ network và phát các chunk.

WebFlux sử dụng Reactor/event-loop và non-blocking I/O. Nhiều connection SSE có thể được multiplex trên số lượng thread nhỏ hơn, đặc biệt phù hợp khi workload chủ yếu là network I/O.

WebFlux không tự động nhanh hơn Web MVC. Nếu pipeline chứa API blocking, database blocking hoặc CPU-bound work trên event-loop, lợi ích bị giảm và có thể gây nghẽn event-loop.

Đối với streaming LLM:

```text
WebFlux + reactive ChatModel + non-blocking I/O
=> sử dụng tài nguyên hiệu quả hơn khi có nhiều SSE connection dài.
```

WebFlux cũng không làm inference của LLM nhanh hơn; lợi ích nằm ở concurrency và resource utilization.

## Chạy

Thiết lập API key:

```powershell
$env:ROUTER_API_KEY="YOUR_OPENROUTER_KEY"
```

Chạy:

```bash
./gradlew bootRun
```

Windows:

```powershell
.\gradlew.bat bootRun
```

Gọi:

```bash
curl -N "http://localhost:8080/api/v1/incident/stream?rawMessage=Truck%20engine%20failure&temp=0.3&maxTokens=300"
```

`-N` giúp curl không buffer output.

Header kiểm tra:

```bash
curl -i -N "http://localhost:8080/api/v1/incident/stream?rawMessage=test"
```

Cần thấy:

```text
Content-Type: text/event-stream
X-Accel-Buffering: no
Cache-Control: no-cache
Connection: keep-alive
```

## Minh chứng

Response thực tế sẽ có dạng:

```text
data: Phân

data: tích

data: sự cố

data: ...
```

Các chunk phụ thuộc model/provider nên không nên hard-code token cụ thể vào bài nộp.

Log Spring Boot mẫu:

```text
Started AiLogisticsIncidentStreamApplication
```

Đây là mẫu đối chiếu. Khi nộp bài, hãy chạy thật và chụp console/terminal thực tế.

## GitHub

```bash
git init
git add .
git commit -m "feat: implement reactive incident SSE streaming"
git branch -M main
git remote add origin https://github.com/<YOUR_USERNAME>/ai-logistics-incident-stream.git
git push -u origin main
```

Repository:

```text
https://github.com/<YOUR_USERNAME>/ai-logistics-incident-stream
```

Không commit `ROUTER_API_KEY`.
