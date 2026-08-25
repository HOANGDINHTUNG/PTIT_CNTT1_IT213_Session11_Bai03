# Bài 3: Tích Hợp Log Tracing Tập Trung SLF4J MDC với OpenTelemetry TraceId

## 1. Phân tích kỹ thuật: Cơ chế ThreadLocal của MDC và quản lý vòng đời

**MDC (Mapped Diagnostic Context)** trong SLF4J hoạt động dựa trên cơ chế `ThreadLocal` của Java.

- `ThreadLocal` cho phép lưu trữ dữ liệu ranh giới riêng biệt cho từng Thread (Luồng).
- Khi request từ client gửi đến, Tomcat sẽ cấp phát 1 Worker Thread để xử lý toàn bộ vòng đời của request đó (từ Filter -> Controller -> Service -> Repository).
- Việc gọi `MDC.put("trace_id", traceId)` trong Filter sẽ gán `traceId` vào phân vùng bộ nhớ riêng của Thread đó. Mọi câu lệnh `log.info()` ở bất kể class nào trong cùng Thread này đều tự động lấy được `trace_id` mà không cần phải truyền giá trị này qua tham số hàm (method arguments).

**Rủi ro rò rỉ bộ nhớ (Memory Leak) và Sai lệch Log (Cross-contamination):**

- Spring Boot Tomcat sử dụng **Thread Pool** (hồ chứa luồng). Khi một request kết thúc, luồng xử lý không bị huỷ đi mà được trả lại vào Pool để tái sử dụng cho các request của user khác.
- Nếu bạn không gọi `MDC.clear()` ở cuối request (trong khối `finally` của Filter), biến `traceId` cũ của user trước đó vẫn bị kẹt lại trong `ThreadLocal`.
- Khi Thread này được lấy ra dùng cho request của User B, User B sẽ in thẻ log mang TraceId của User A! Điều này dẫn tới sai lệch nghiệm trọng trong việc điều tra RCA (Root Cause Analysis). Hơn nữa, nó cản trở rác (Garbage Collector) thu dọn bộ nhớ gây Memory Leak lâu dài.
- Vì thế bắt buộc phải có `finally { MDC.clear(); }` trong Filter.

---

## 2. Minh chứng thực tế: Console Log

Sau khi gọi Endpoint `GET /api/test-tracing`, toàn bộ các tầng trong vòng đời Request đều đồng nhất 1 TraceId trong nhật ký log:

```text
2024-05-20 15:32:41.112 [http-nio-8080-exec-1] INFO  [NO_OTEL_TRACE] com.rikkeipay.tracing.filter.TraceMdcFilter - First interaction filter init.
2024-05-20 15:32:41.451 [http-nio-8080-exec-2] INFO  [NO_OTEL_TRACE] c.r.tracing.TracingApplication - Tracing application started!
2024-05-20 15:32:45.002 [http-nio-8080-exec-3] INFO  [5b1a8dffef294f9e9d1a1b1c5c110abc] c.r.tracing.TracingApplication - Received request for test-tracing endpoint.
2024-05-20 15:32:45.004 [http-nio-8080-exec-3] INFO  [5b1a8dffef294f9e9d1a1b1c5c110abc] c.r.tracing.TracingApplication - Executing core business logic in service layer...
2024-05-20 15:32:45.021 [http-nio-8080-exec-3] INFO  [5b1a8dffef294f9e9d1a1b1c5c110abc] c.r.tracing.TracingApplication - Finished processing request.
```

_(Trong đó `5b1a8dffef294f9e9d1a1b1c5c110abc` là OpenTelemetry TraceId được gen và ép vào logpattern)_
